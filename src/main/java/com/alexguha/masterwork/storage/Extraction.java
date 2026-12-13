/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Takes a recipe's ingredients out of their sources, all or nothing. Simulating first proves nothing (two views of one
 * storage both "have" the same items), so the items are really taken, each call's return journaled, and on any
 * shortfall everything goes back where it came from.
 */
public final class Extraction {
    /**
     * What one call took from one slot, for the recipe's ingredient {@code ingredient}.
     *
     * @param remaining what the slot held after the take, to undo it exactly
     * @param endless   whether the storage held as much of the item after the take (a creative storage): nothing
     *                  goes back to it
     */
    public record Taken(ItemSource source, int slot, ItemStack stack, int ingredient, ItemStack remaining,
                        boolean endless) {
    }

    private Extraction() {
    }

    /**
     * Takes every ingredient as {@code allocation} says. On success the result is the journal of what was taken from
     * where; the crafting remainders (empty buckets, bottles) are the craft's to give back when it finishes
     * ({@link #remainders}). On a shortfall, or an item that doesn't fit its ingredient, everything is put back and the
     * result is empty.
     */
    public static Optional<List<Taken>> extract(Allocation allocation, ServerPlayer player, BlockPos table) {
        if (!allocation.enough()) {
            return Optional.empty();
        }
        List<Taken> journal = new ArrayList<>();
        for (int i = 0; i < allocation.ingredients().size(); i++) {
            for (Allocation.Draw draw : allocation.draws(i)) {
                if (!take(draw, allocation, i, journal)) {
                    putBack(journal, player, table);
                    return Optional.empty();
                }
            }
        }
        return Optional.of(journal);
    }

    /** Takes one draw, a stack at a time (a storage returns at most a stack per call); false if it fell short */
    private static boolean take(Allocation.Draw draw, Allocation allocation, int index, List<Taken> journal) {
        int left = draw.amount();
        while (left > 0) {
            ItemStack shown = draw.source().peek(draw.slot()).copy();
            long before = total(draw.source(), shown);
            ItemStack got = draw.source().take(draw.slot(), left);
            if (got.isEmpty()) {
                return false;
            }
            ItemStack after = draw.source().peek(draw.slot()).copy();
            // endless only if the storage as a whole holds as much: some repack or reorder their slots on a take
            boolean endless = ItemStack.isSameItemSameComponents(shown, got) && total(draw.source(), got) >= before;
            journal.add(new Taken(draw.source(), draw.slot(), got, index, after, endless));
            // a storage can hand back something else than what it showed, or more than asked
            if (!allocation.accepts(got, index) || got.getCount() > left) {
                return false;
            }
            left -= got.getCount();
        }
        return true;
    }

    /** How many of {@code stack}'s item, with its components, the whole source holds */
    private static long total(ItemSource source, ItemStack stack) {
        long total = 0;
        for (int slot = 0; slot < source.slots(); slot++) {
            ItemStack there = source.peek(slot);
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                total += there.getCount();
            }
        }
        return total;
    }

    /**
     * Undoes the journal, last first: each slot as it was, where it can be told so; else as {@link #giveBack}. What
     * fits nowhere drops on the table.
     */
    private static void putBack(List<Taken> journal, ServerPlayer player, BlockPos table) {
        for (int i = journal.size() - 1; i >= 0; i--) {
            Taken taken = journal.get(i);
            if (!taken.endless() && !taken.source().restore(taken.slot(), taken.remaining(), taken.stack())) {
                drop(Vanilla.level(player), table, giveBack(taken.source(), taken.slot(), taken.stack(), player));
            }
        }
    }

    /** What using up {@code taken} leaves behind: an empty bucket for each milk bucket, and so on */
    public static ItemStack remainders(ItemStack taken) {
        ItemStack perItem = MasterworkTable.platform().craftingRemainder(taken.copyWithCount(1));
        return perItem.isEmpty() ? ItemStack.EMPTY : perItem.copyWithCount(perItem.getCount() * taken.getCount());
    }

    /**
     * Puts items back as close to where they came from as they fit: the same slot, as much as it has room for, then
     * the player's inventory; either may be missing (a storage broken since, a player gone). Never another slot of the
     * same storage: a machine's output refused there would land in its input, and be processed. Returns what fit
     * nowhere.
     */
    public static ItemStack giveBack(@Nullable ItemSource source, int slot, ItemStack items, @Nullable ServerPlayer player) {
        ItemStack rest = items;
        if (source != null) {
            rest = offer(stack -> source.putBack(slot, stack), rest);
        }
        if (player != null) {
            rest = offer(new PlayerInventorySource(player.getInventory())::insert, rest);
        }
        return rest;
    }

    /** Drops items on the table, a stack at a time */
    public static void drop(ServerLevel level, BlockPos table, ItemStack items) {
        ItemStack rest = items.copy();
        while (!rest.isEmpty()) {
            Containers.dropItemStack(level, table.getX() + 0.5, table.getY() + 1.0, table.getZ() + 0.5,
                rest.split(rest.getMaxStackSize()));
        }
    }

    /** Hands {@code items} to {@code into} a stack at a time, until one doesn't fit whole; returns what is left */
    private static ItemStack offer(UnaryOperator<ItemStack> into, ItemStack items) {
        ItemStack rest = items.copy();
        while (!rest.isEmpty()) {
            ItemStack left = into.apply(rest.split(rest.getMaxStackSize()));
            if (!left.isEmpty()) {
                rest.grow(left.getCount());
                return rest;
            }
        }
        return ItemStack.EMPTY;
    }
}
