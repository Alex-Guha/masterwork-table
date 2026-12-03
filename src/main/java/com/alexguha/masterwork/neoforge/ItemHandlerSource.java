/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.storage.ItemSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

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
        return handler.insertItem(slot, stack, false);
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(handler, stack, false);
    }

    @Override
    public Object identity() {
        return handler;
    }
}
