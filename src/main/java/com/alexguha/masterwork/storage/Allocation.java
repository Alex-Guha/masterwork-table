/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.storage;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.CountedIngredient;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * How a recipe's ingredients would be drawn from a list of sources: how many of each are available, and which slots
 * each would take from. Counting and crafting use the same allocation, so the counts shown never promise a craft that
 * fails. When ingredients overlap ({@code #planks} and {@code oak_planks}), the most specific (the one matching the
 * fewest items) is served first, and the others count only what it leaves.
 */
public final class Allocation {
    /** {@code amount} items to take from one slot of one source */
    public record Draw(ItemSource source, int slot, int amount) {
    }

    private final List<CountedIngredient> ingredients;
    private final long[] available;
    private final List<List<Draw>> draws;

    private Allocation(List<CountedIngredient> ingredients, long[] available, List<List<Draw>> draws) {
        this.ingredients = ingredients;
        this.available = available;
        this.draws = draws;
    }

    /**
     * Every slot with items in the sources, read once: a menu counts all its recipes from one stock. The sources in the
     * order they are drawn from: the player's inventory first, as {@link SourceScanner} lists them.
     */
    public static final class Stock {
        private final List<ItemSource> sources = new ArrayList<>();
        private final List<Integer> slots = new ArrayList<>();
        private final List<ItemStack> stacks = new ArrayList<>();

        public static Stock of(List<ItemSource> sources) {
            Stock stock = new Stock();
            // two sources can show the same stack (both halves of a double chest, a storage controller and its
            // drawers): a stack already seen is counted once
            Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            for (ItemSource source : sources) {
                for (int index = 0; index < source.slots(); index++) {
                    ItemStack stack = source.peek(index);
                    if (!stack.isEmpty() && seen.add(stack)) {
                        stock.sources.add(source);
                        stock.slots.add(index);
                        stock.stacks.add(stack);
                    }
                }
            }
            return stock;
        }
    }

    public static Allocation of(List<CountedIngredient> ingredients, List<ItemSource> sources) {
        return of(ingredients, Stock.of(sources));
    }

    public static Allocation of(List<CountedIngredient> ingredients, Stock stock) {
        // how many items of each slot no ingredient has claimed yet
        int[] unclaimed = new int[stock.stacks.size()];
        for (int slot = 0; slot < unclaimed.length; slot++) {
            unclaimed[slot] = stock.stacks.get(slot).getCount();
        }
        long[] available = new long[ingredients.size()];
        List<List<Draw>> draws = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            draws.add(new ArrayList<>());
        }
        List<Integer> mostSpecificFirst = IntStream.range(0, ingredients.size()).boxed()
            .sorted(Comparator.comparingInt(i -> ingredients.get(i).ingredient().getItems().length))
            .toList();
        for (int i : mostSpecificFirst) {
            Ingredient ingredient = ingredients.get(i).ingredient();
            long needed = ingredients.get(i).count();
            for (int slot = 0; slot < unclaimed.length; slot++) {
                if (unclaimed[slot] == 0 || !usable(stock.stacks.get(slot), ingredient)) {
                    continue;
                }
                available[i] += unclaimed[slot];
                int claimed = (int) Math.min(unclaimed[slot], needed);
                if (claimed > 0) {
                    draws.get(i).add(new Draw(stock.sources.get(slot), stock.slots.get(slot), claimed));
                    unclaimed[slot] -= claimed;
                    needed -= claimed;
                }
            }
        }
        return new Allocation(ingredients, available, draws);
    }

    /**
     * Whether a stack may be used for an ingredient. Like the recipe book's autofill, the table never takes damaged,
     * enchanted or renamed items, nor shulker boxes or bundles with something in them, unless the ingredient asks
     * for such items itself.
     */
    public static boolean usable(ItemStack stack, Ingredient ingredient) {
        if (!ingredient.test(stack)) {
            return false;
        }
        if (MasterworkTable.platform().testsComponents(ingredient)) {
            return true;
        }
        return !stack.isDamaged()
            && !stack.isEnchanted()
            && !stack.has(DataComponents.CUSTOM_NAME)
            && stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().findAny().isEmpty()
            && stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).isEmpty();
    }

    public List<CountedIngredient> ingredients() {
        return ingredients;
    }

    /** How many items ingredient {@code index} can use, after more specific ingredients took theirs */
    public long available(int index) {
        return available[index];
    }

    /** Whether there is enough of every ingredient to craft */
    public boolean enough() {
        for (int i = 0; i < ingredients.size(); i++) {
            if (available[i] < ingredients.get(i).count()) {
                return false;
            }
        }
        return true;
    }

    /** The slots ingredient {@code index} takes from, and how many from each */
    public List<Draw> draws(int index) {
        return draws.get(index);
    }
}
