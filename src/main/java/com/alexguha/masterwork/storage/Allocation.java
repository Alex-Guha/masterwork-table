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

    /** One slot with items in it, and how many of them no ingredient has claimed yet */
    private static final class Slot {
        final ItemSource source;
        final int index;
        final ItemStack stack;
        int unclaimed;

        Slot(ItemSource source, int index, ItemStack stack) {
            this.source = source;
            this.index = index;
            this.stack = stack;
            this.unclaimed = stack.getCount();
        }
    }

    /** The sources in the order they are drawn from: the player's inventory first, as {@link SourceScanner} lists them */
    public static Allocation of(List<CountedIngredient> ingredients, List<ItemSource> sources) {
        List<Slot> slots = new ArrayList<>();
        // two sources can show the same stack (both halves of a double chest, a storage controller and its drawers):
        // a stack already seen is counted once
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ItemSource source : sources) {
            for (int index = 0; index < source.slots(); index++) {
                ItemStack stack = source.peek(index);
                if (!stack.isEmpty() && seen.add(stack)) {
                    slots.add(new Slot(source, index, stack));
                }
            }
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
            for (Slot slot : slots) {
                if (slot.unclaimed == 0 || !usable(slot.stack, ingredient)) {
                    continue;
                }
                available[i] += slot.unclaimed;
                int claimed = (int) Math.min(slot.unclaimed, needed);
                if (claimed > 0) {
                    draws.get(i).add(new Draw(slot.source, slot.index, claimed));
                    slot.unclaimed -= claimed;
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
