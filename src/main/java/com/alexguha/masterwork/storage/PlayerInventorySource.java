/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The crafting player's main inventory and hotbar (not armor or offhand): the first source of every craft */
public record PlayerInventorySource(Inventory inventory) implements ItemSource {
    @Override
    public int slots() {
        return inventory.items.size();
    }

    @Override
    public ItemStack peek(int slot) {
        return inventory.items.get(slot);
    }

    @Override
    public ItemStack take(int slot, int amount) {
        return inventory.removeItem(slot, amount);
    }

    @Override
    public ItemStack putBack(int slot, ItemStack stack) {
        ItemStack inSlot = inventory.items.get(slot);
        if (inSlot.isEmpty()) {
            int fits = Math.min(stack.getCount(), stack.getMaxStackSize());
            inventory.setItem(slot, stack.copyWithCount(fits));
            return stack.copyWithCount(stack.getCount() - fits);
        }
        if (!ItemStack.isSameItemSameComponents(inSlot, stack)) {
            return stack;
        }
        int fits = Math.min(stack.getCount(), inSlot.getMaxStackSize() - inSlot.getCount());
        inSlot.grow(fits);
        inventory.setChanged();
        return stack.copyWithCount(stack.getCount() - fits);
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        ItemStack rest = stack.copy();
        inventory.add(rest);       // takes what fits and leaves the rest in the stack it is given
        return rest;
    }

    @Override
    public Object identity() {
        return inventory;
    }

    @Override
    public @Nullable BlockPos pos() {
        return null;
    }
}
