/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge;

import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A block's item storage on Forge (its block entity's {@code ForgeCapabilities.ITEM_HANDLER}, asked with no side). Another mod's
 * handler that throws is taken as holding and giving nothing and refusing what is returned (which then goes to the
 * player), and is named in the log once, so one broken block can't break the table's menu or lose a craft's items.
 * {@code faces} is the container when the handler is Forge's own wrapper of one that says per face which slots it gives
 * ({@link WorldlyContainer}): Forge gives every block entity on a vanilla container base that wrapper for any side,
 * so with no side it gives every slot, a machine's inputs and fuel included; only what a hopper below could pull counts.
 */
record ItemHandlerSource(IItemHandler handler, BlockPos pos, @Nullable WorldlyContainer faces) implements ItemSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();

    @Override
    public int slots() {
        return guard(handler::getSlots, 0);
    }

    @Override
    public ItemStack peek(int slot) {
        return guard(() -> handler.getStackInSlot(slot), ItemStack.EMPTY);
    }

    @Override
    public boolean gives(int slot) {
        return guard(() -> {
            ItemStack one = handler.extractItem(slot, 1, true);
            return !one.isEmpty() && ItemStack.isSameItemSameComponents(one, handler.getStackInSlot(slot))
                && facesGive(slot, handler.getStackInSlot(slot));
        }, false);
    }

    /**
     * Whether a hopper below could pull this stack out of the slot: the bottom face lists it and lets it out. Only the
     * bottom: a furnace lists its input on top and its fuel on the sides, and lets them out there
     */
    private boolean facesGive(int slot, ItemStack stack) {
        if (faces == null) {
            return true;
        }
        int[] listed = faces.getSlotsForFace(Direction.DOWN);
        if (listed == null) {
            return false;   // some mods' containers answer null for a face that lists nothing
        }
        for (int slotOfFace : listed) {
            if (slotOfFace == slot) {
                return faces.canTakeItemThroughFace(slot, stack, Direction.DOWN);
            }
        }
        return false;
    }

    @Override
    public ItemStack take(int slot, int amount) {
        return guard(() -> facesGive(slot, handler.getStackInSlot(slot)) ? handler.extractItem(slot, amount, false)
            : ItemStack.EMPTY, ItemStack.EMPTY);
    }

    @Override
    public ItemStack putBack(int slot, ItemStack stack) {
        return guard(() -> {
            ItemStack there = handler.getStackInSlot(slot);
            if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
                return stack;
            }
            int room = Math.min(stack.getCount(), Math.max(0, handler.getSlotLimit(slot) - there.getCount()));
            if (room == 0) {
                return stack;
            }
            ItemStack left = handler.insertItem(slot, stack.copyWithCount(room), false);
            return stack.copyWithCount(stack.getCount() - room + left.getCount());
        }, stack);
    }

    @Override
    public boolean restore(int slot, ItemStack remaining, ItemStack taken) {
        return guard(() -> {
            if (!(handler instanceof IItemHandlerModifiable modifiable)
                || !ItemStack.matches(handler.getStackInSlot(slot), remaining)
                || !remaining.isEmpty() && !ItemStack.isSameItemSameComponents(remaining, taken)
                || remaining.getCount() + taken.getCount() > taken.getMaxStackSize()) {
                return false;
            }
            modifiable.setStackInSlot(slot, taken.copyWithCount(remaining.getCount() + taken.getCount()));
            return true;
        }, false);
    }

    @Override
    public Object identity() {
        return handler;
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
