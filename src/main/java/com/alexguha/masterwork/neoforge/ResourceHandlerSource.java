/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.neoforge.mixin.CombinedResourceHandlerInvoker;
import com.alexguha.masterwork.neoforge.mixin.VanillaContainerWrapperAccessor;
import com.alexguha.masterwork.neoforge.mixin.WorldlyContainerWrapperAccessor;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A block's item storage on NeoForge from 1.21.9 ({@code Capabilities.Item.BLOCK}, asked with no side), what
 * {@link ItemHandlerSource} is before: each index a slot. A vanilla container (alone, or the halves of a double chest)
 * is read through its own stacks, so a stack two storages show counts once and a take of this tick is undone exactly,
 * as {@code setStackInSlot} did; other storage through its resources, and a take undone by an insert of all of it into
 * the same slot. Items go back only into the slot they came from. Another mod's handler that throws is taken as holding
 * and giving nothing and refusing what is returned, named in the log once.
 */
final class ResourceHandlerSource implements ItemSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();

    private final ResourceHandler<ItemResource> handler;
    private final BlockPos pos;

    ResourceHandlerSource(ResourceHandler<ItemResource> handler, BlockPos pos) {
        this.handler = handler;
        this.pos = pos;
    }

    /** A vanilla container's slot behind an index */
    private record Live(Container container, int slot) {
    }

    private @Nullable Live live(int index) {
        if (handler instanceof VanillaContainerWrapper wrapper) {
            return new Live(((VanillaContainerWrapperAccessor) wrapper).masterwork$container(), index);
        }
        // with no side, a worldly container's index is its slot
        if (handler instanceof WorldlyContainerWrapper wrapper
                && ((WorldlyContainerWrapperAccessor) wrapper).masterwork$side() == null) {
            return new Live(((WorldlyContainerWrapperAccessor) wrapper).masterwork$container(), index);
        }
        if (handler instanceof CombinedResourceHandler<?> combined) {
            CombinedResourceHandlerInvoker parts = (CombinedResourceHandlerInvoker) combined;
            int part = parts.masterwork$handlerIndex(index);
            if (parts.masterwork$handler(part) instanceof VanillaContainerWrapper wrapper) {
                return new Live(((VanillaContainerWrapperAccessor) wrapper).masterwork$container(),
                    parts.masterwork$slot(index, part));
            }
        }
        return null;
    }

    @Override
    public int slots() {
        return guard(handler::size, 0);
    }

    @Override
    public ItemStack peek(int slot) {
        return guard(() -> {
            Live live = live(slot);
            if (live != null) {
                return live.container().getItem(live.slot());
            }
            ItemResource resource = handler.getResource(slot);
            return resource.isEmpty() ? ItemStack.EMPTY : resource.toStack(handler.getAmountAsInt(slot));
        }, ItemStack.EMPTY);
    }

    @Override
    public boolean gives(int slot) {
        return guard(() -> {
            ItemResource resource = handler.getResource(slot);
            if (resource.isEmpty()) {
                return false;
            }
            try (Transaction simulation = Transaction.openRoot()) {
                return handler.extract(slot, resource, 1, simulation) == 1;
            }
        }, false);
    }

    @Override
    public ItemStack take(int slot, int amount) {
        return guard(() -> {
            ItemResource resource = handler.getResource(slot);
            if (resource.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int taken = handler.extract(slot, resource, amount, transaction);
                transaction.commit();
                return taken <= 0 ? ItemStack.EMPTY : resource.toStack(taken);
            }
        }, ItemStack.EMPTY);
    }

    @Override
    public ItemStack putBack(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        return guard(() -> {
            ItemResource resource = ItemResource.of(stack);
            ItemResource there = handler.getResource(slot);
            if (!there.isEmpty() && !there.equals(resource)) {
                return stack;
            }
            long room = Math.min(stack.getCount(),
                Math.max(0, handler.getCapacityAsLong(slot, resource) - handler.getAmountAsLong(slot)));
            if (room == 0) {
                return stack;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int inserted = handler.insert(slot, resource, (int) room, transaction);
                transaction.commit();
                return stack.copyWithCount(stack.getCount() - inserted);
            }
        }, stack);
    }

    @Override
    public boolean restore(int slot, ItemStack remaining, ItemStack taken) {
        if (taken.isEmpty()) {
            return false;
        }
        return guard(() -> {
            if (!ItemStack.matches(peek(slot), remaining)
                || !remaining.isEmpty() && !ItemStack.isSameItemSameComponents(remaining, taken)
                || remaining.getCount() + taken.getCount() > taken.getMaxStackSize()) {
                return false;
            }
            Live live = live(slot);
            if (live != null) {
                // the slot set back to what it held: a machine's output takes no inserts
                live.container().setItem(live.slot(), taken.copyWithCount(remaining.getCount() + taken.getCount()));
                live.container().setChanged();
                return true;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                // all of it into this slot, or nothing
                if (handler.insert(slot, ItemResource.of(taken), taken.getCount(), transaction) != taken.getCount()) {
                    return false;
                }
                transaction.commit();
                return true;
            }
        }, false);
    }

    @Override
    public Object identity() {
        return handler;
    }

    @Override
    public BlockPos pos() {
        return pos;
    }

    /** {@code call}'s answer, or {@code fallback} if the handler throws */
    private <T> T guard(Supplier<T> call, T fallback) {
        try {
            return call.get();
        } catch (RuntimeException e) {
            if (FAILED.add(handler.getClass())) {
                LOGGER.error("The item storage at {} ({}) failed; the table takes it as empty (add its block to "
                    + "#masterwork:not_a_source to leave it out)", pos, handler.getClass().getName(), e);
            }
            return fallback;
        }
    }
}
