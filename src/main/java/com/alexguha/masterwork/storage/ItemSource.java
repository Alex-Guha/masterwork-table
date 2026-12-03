/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One inventory the table may draw from: the crafting player's own, or a block's (a chest, a barrel, a drawer...),
 * seen as numbered slots. Each loader wraps its own item storage in it.
 */
public interface ItemSource {
    int slots();

    /** What the slot holds, for counting only: never modify it (it may be the inventory's own stack) */
    ItemStack peek(int slot);

    /**
     * Whether the slot would hand over what {@link #peek} shows: some storage shows items it never gives up (a machine's
     * input, a block that only gives from a side). Only what it would give counts.
     */
    default boolean gives(int slot) {
        return true;
    }

    /** Takes up to {@code amount} from the slot and returns what was taken, which may be less, or another item */
    ItemStack take(int slot, int amount);

    /**
     * Puts {@code stack} back into the slot it was taken from and returns what didn't fit: no more than the slot has room
     * for, so storage that destroys what overflows (void upgrades) has nothing to destroy
     */
    ItemStack putBack(int slot, ItemStack stack);

    /**
     * Undoes a take made this tick, if the slot still holds what the take left ({@code remaining}): the slot gets back
     * exactly what it held. False if it can't, and nothing changed.
     */
    default boolean restore(int slot, ItemStack remaining, ItemStack taken) {
        return false;
    }

    /** The object behind this source: two sources with the same one are the same storage, seen from two blocks */
    Object identity();

    /** Where the block is, for the draw-in; null for the player's inventory */
    @Nullable BlockPos pos();
}
