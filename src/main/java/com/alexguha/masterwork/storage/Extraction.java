/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import com.alexguha.masterwork.MasterworkTable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Takes a recipe's ingredients out of their sources, all or nothing. Simulating first proves nothing (two views of one
 * storage both "have" the same items), so the items are really taken, each call's return journaled, and on any
 * shortfall everything goes back where it came from.
 */
public final class Extraction {
    /** What one call took from one slot, for the recipe's ingredient {@code ingredient} */
    public record Taken(ItemSource source, int slot, ItemStack stack, int ingredient) {
    }

    private Extraction() {
    }

    /**
     * Takes every ingredient as {@code allocation} says. On success the ingredients are used up, their crafting
     * remainders (empty buckets, bottles) are back where the items came from, and the result is the journal of what
     * was taken from where. On a shortfall, or an item that doesn't fit its ingredient, everything is put back and the
     * result is empty.
     */
    public static Optional<List<Taken>> extract(Allocation allocation, ServerPlayer player, BlockPos table) {
        if (!allocation.enough()) {
            return Optional.empty();
        }
        List<Taken> journal = new ArrayList<>();
        for (int i = 0; i < allocation.ingredients().size(); i++) {
            Ingredient ingredient = allocation.ingredients().get(i).ingredient();
            for (Allocation.Draw draw : allocation.draws(i)) {
                if (!take(draw, ingredient, i, journal)) {
                    putBack(journal, player, table);
                    return Optional.empty();
                }
            }
        }
        returnRemainders(journal, player, table);
        return Optional.of(journal);
    }

    /** Takes one draw, a stack at a time (a storage returns at most a stack per call); false if it fell short */
    private static boolean take(Allocation.Draw draw, Ingredient ingredient, int index, List<Taken> journal) {
        int left = draw.amount();
        while (left > 0) {
            ItemStack got = draw.source().take(draw.slot(), left);
            if (got.isEmpty()) {
                return false;
            }
            journal.add(new Taken(draw.source(), draw.slot(), got, index));
            // a storage can hand back something else than what it showed, or more than asked
            if (!Allocation.usable(got, ingredient) || got.getCount() > left) {
                return false;
            }
            left -= got.getCount();
        }
        return true;
    }

    /** Undoes the journal, last first */
    private static void putBack(List<Taken> journal, ServerPlayer player, BlockPos table) {
        for (int i = journal.size() - 1; i >= 0; i--) {
            Taken taken = journal.get(i);
            giveBack(taken.source(), taken.slot(), taken.stack(), player, table);
        }
    }

    private static void returnRemainders(List<Taken> journal, ServerPlayer player, BlockPos table) {
        for (Taken taken : journal) {
            ItemStack perItem = MasterworkTable.platform().craftingRemainder(taken.stack().copyWithCount(1));
            if (!perItem.isEmpty()) {
                ItemStack all = perItem.copyWithCount(perItem.getCount() * taken.stack().getCount());
                giveBack(taken.source(), taken.slot(), all, player, table);
            }
        }
    }

    /**
     * Puts items back as close to where they came from as they fit: the same slot, then the same inventory, then the
     * player's inventory, then dropped on the table
     */
    private static void giveBack(ItemSource source, int slot, ItemStack items, ServerPlayer player, BlockPos table) {
        ItemStack rest = offer(stack -> source.putBack(slot, stack), items);
        rest = offer(source::insert, rest);
        rest = offer(new PlayerInventorySource(player.getInventory())::insert, rest);
        while (!rest.isEmpty()) {
            Containers.dropItemStack(player.serverLevel(), table.getX() + 0.5, table.getY() + 1.0, table.getZ() + 0.5,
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
