/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.storage.ItemSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** A block's item storage on NeoForge (its {@code Capabilities.ItemHandler.BLOCK}, asked with no side) */
record ItemHandlerSource(IItemHandler handler, BlockPos pos) implements ItemSource {
    @Override
    public int slots() {
        return handler.getSlots();
    }

    @Override
    public ItemStack peek(int slot) {
        return handler.getStackInSlot(slot);
    }

    @Override
    public boolean gives(int slot) {
        ItemStack one = handler.extractItem(slot, 1, true);
        return !one.isEmpty() && ItemStack.isSameItemSameComponents(one, handler.getStackInSlot(slot));
    }

    @Override
    public ItemStack take(int slot, int amount) {
        return handler.extractItem(slot, amount, false);
    }

    @Override
    public ItemStack putBack(int slot, ItemStack stack) {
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
    }

    @Override
    public boolean restore(int slot, ItemStack remaining, ItemStack taken) {
        if (!(handler instanceof IItemHandlerModifiable modifiable)
            || !ItemStack.matches(handler.getStackInSlot(slot), remaining)
            || !remaining.isEmpty() && !ItemStack.isSameItemSameComponents(remaining, taken)
            || remaining.getCount() + taken.getCount() > taken.getMaxStackSize()) {
            return false;
        }
        modifiable.setStackInSlot(slot, taken.copyWithCount(remaining.getCount() + taken.getCount()));
        return true;
    }

    @Override
    public Object identity() {
        return handler;
    }
}
