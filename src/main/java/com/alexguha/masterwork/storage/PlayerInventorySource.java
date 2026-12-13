/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import com.alexguha.masterwork.platform.Vanilla;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The crafting player's main inventory and hotbar (not armor or offhand): the first source of every craft */
public record PlayerInventorySource(Inventory inventory) implements ItemSource {
    @Override
    public int slots() {
        return Vanilla.mainItems(inventory).size();
    }

    @Override
    public ItemStack peek(int slot) {
        return Vanilla.mainItems(inventory).get(slot);
    }

    @Override
    public ItemStack take(int slot, int amount) {
        return inventory.removeItem(slot, amount);
    }

    @Override
    public ItemStack putBack(int slot, ItemStack stack) {
        ItemStack inSlot = Vanilla.mainItems(inventory).get(slot);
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

    /**
     * Puts {@code stack} wherever it fits and returns what didn't: onto stacks of the same item first, then into empty
     * slots. Not {@code Inventory.add}: for a player in creative mode it deletes whatever doesn't fit.
     */
    public ItemStack insert(ItemStack stack) {
        ItemStack rest = stack.copy();
        for (int slot = 0; slot < slots() && !rest.isEmpty(); slot++) {
            if (ItemStack.isSameItemSameComponents(peek(slot), rest)) {
                rest = putBack(slot, rest);
            }
        }
        for (int slot = 0; slot < slots() && !rest.isEmpty(); slot++) {
            if (peek(slot).isEmpty()) {
                rest = putBack(slot, rest);
            }
        }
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
