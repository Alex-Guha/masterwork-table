/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric;

import com.alexguha.masterwork.fabric.mixin.SingleStackStorageAccessor;
import com.alexguha.masterwork.storage.ItemSource;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A block's item storage on Fabric (its {@code ItemStorage.SIDED}, asked with no side), seen as slots: a slotted
 * storage's own slots (vanilla containers and most mods'), or else the views it lists when the source is made, used
 * for that tick. Items go back only into the slot they came from, never elsewhere in the storage (an insert into the
 * whole storage may land in a machine's input); a storage without slots takes nothing back, and returns go to the
 * player. Another mod's storage that throws is taken as holding and giving nothing and refusing what is returned, and
 * is named in the log once, as on NeoForge.
 */
public final class StorageSource implements ItemSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<Class<?>> FAILED = ConcurrentHashMap.newKeySet();

    private final Storage<ItemVariant> storage;
    private final BlockPos pos;
    /** The slots: {@link SingleSlotStorage}s when the storage has slots, else its views */
    private final List<? extends StorageView<ItemVariant>> slots;
    private final boolean slotted;
    /**
     * A container that says per face which slots it gives ({@link WorldlyContainer}), when the storage is Fabric's
     * wrapper of it: with no side, that wrapper gives every slot whatever the faces allow (a safe, a present, a grave)
     */
    private final @Nullable WorldlyContainer faces;

    public StorageSource(Storage<ItemVariant> storage, BlockPos pos, @Nullable WorldlyContainer faces) {
        this.storage = storage;
        this.pos = pos;
        List<? extends StorageView<ItemVariant>> found;
        boolean hasSlots = storage instanceof SlottedStorage<ItemVariant>;
        try {
            if (storage instanceof SlottedStorage<ItemVariant> withSlots) {
                found = withSlots.getSlots();
            } else {
                List<StorageView<ItemVariant>> views = new ArrayList<>();
                storage.iterator().forEachRemaining(views::add);
                found = views;
            }
        } catch (RuntimeException e) {
            failed(e);
            found = List.of();
            hasSlots = false;
        }
        this.slots = found;
        this.slotted = hasSlots;
        this.faces = faces != null && storage instanceof InventoryStorage && found.size() == faces.getContainerSize()
            ? faces : null;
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
    public int slots() {
        return guard(slots::size, 0);
    }

    @Override
    public ItemStack peek(int slot) {
        return guard(() -> {
            StorageView<ItemVariant> view = slots.get(slot);
            if (view instanceof SingleStackStorage stack) {
                return ((SingleStackStorageAccessor) stack).masterwork$getStack();
            }
            if (view.isResourceBlank() || view.getAmount() <= 0) {
                return ItemStack.EMPTY;
            }
            return view.getResource().toStack((int) Math.min(view.getAmount(), Integer.MAX_VALUE));
        }, ItemStack.EMPTY);
    }

    @Override
    public boolean gives(int slot) {
        return guard(() -> {
            StorageView<ItemVariant> view = slots.get(slot);
            if (view.isResourceBlank() || !facesGive(slot, peek(slot))) {
                return false;
            }
            try (Transaction simulation = Transaction.openOuter()) {
                return view.extract(view.getResource(), 1, simulation) == 1;
            }
        }, false);
    }

    @Override
    public ItemStack take(int slot, int amount) {
        return guard(() -> {
            StorageView<ItemVariant> view = slots.get(slot);
            if (view.isResourceBlank() || amount <= 0 || !facesGive(slot, peek(slot))) {
                return ItemStack.EMPTY;
            }
            ItemVariant resource = view.getResource();
            try (Transaction transaction = Transaction.openOuter()) {
                long taken = view.extract(resource, amount, transaction);
                transaction.commit();
                return taken <= 0 ? ItemStack.EMPTY : resource.toStack((int) taken);
            }
        }, ItemStack.EMPTY);
    }

    @Override
    public ItemStack putBack(int slot, ItemStack stack) {
        if (!slotted || stack.isEmpty()) {
            return stack;
        }
        return guard(() -> {
            SingleSlotStorage<ItemVariant> target = (SingleSlotStorage<ItemVariant>) slots.get(slot);
            ItemVariant variant = ItemVariant.of(stack);
            if (!target.isResourceBlank() && !target.getResource().equals(variant)) {
                return stack;
            }
            long room = Math.min(stack.getCount(), Math.max(0, target.getCapacity() - target.getAmount()));
            if (room == 0) {
                return stack;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = target.insert(variant, room, transaction);
                transaction.commit();
                return stack.copyWithCount(stack.getCount() - (int) inserted);
            }
        }, stack);
    }

    @Override
    public boolean restore(int slot, ItemStack remaining, ItemStack taken) {
        if (!slotted || taken.isEmpty()) {
            return false;
        }
        return guard(() -> {
            SingleSlotStorage<ItemVariant> target = (SingleSlotStorage<ItemVariant>) slots.get(slot);
            if (!ItemStack.matches(peek(slot), remaining)
                || !remaining.isEmpty() && !ItemStack.isSameItemSameComponents(remaining, taken)
                || remaining.getCount() + taken.getCount() > taken.getMaxStackSize()) {
                return false;
            }
            if (target instanceof SingleStackStorage stack) {
                // the slot set back to what it held, as NeoForge's setStackInSlot: a machine's output takes no inserts.
                // In a transaction, so the storage's commit hook runs (it marks the block changed, and storages built
                // on it tell their own listeners there)
                try (Transaction transaction = Transaction.openOuter()) {
                    stack.updateSnapshots(transaction);
                    ((SingleStackStorageAccessor) stack).masterwork$setStack(taken.copyWithCount(remaining.getCount() + taken.getCount()));
                    transaction.commit();
                }
                return true;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                // all of it into this slot, or nothing
                if (target.insert(ItemVariant.of(taken), taken.getCount(), transaction) != taken.getCount()) {
                    return false;
                }
                transaction.commit();
                return true;
            }
        }, false);
    }

    @Override
    public Object identity() {
        return storage;
    }

    @Override
    public BlockPos pos() {
        return pos;
    }

    /** {@code call}'s answer, or {@code fallback} if the storage throws */
    private <T> T guard(Supplier<T> call, T fallback) {
        try {
            return call.get();
        } catch (RuntimeException e) {
            failed(e);
            return fallback;
        }
    }

    private void failed(RuntimeException e) {
        if (FAILED.add(storage.getClass())) {
            LOGGER.error("The item storage at {} ({}) failed; the table takes it as empty (add its block to "
                + "#masterwork:not_a_source to leave it out)", pos, storage.getClass().getName(), e);
        }
    }
}
