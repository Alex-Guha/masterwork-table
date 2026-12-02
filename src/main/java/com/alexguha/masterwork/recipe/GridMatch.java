/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Whether the ghosts placed in the table's grid fit a recipe. Each ghost must be matched by a different ingredient,
 * wherever it sits: the recipe is shapeless, and ghosts stay where the player put them.
 */
public final class GridMatch {
    private GridMatch() {
    }

    /** Every ghost is one of the recipe's ingredients, each a different one: the recipe list keeps such recipes */
    public static boolean usesAll(List<ItemStack> ghosts, List<CountedIngredient> ingredients) {
        return ghosts.size() <= ingredients.size() && assign(ghosts, 0, ingredients, new boolean[ingredients.size()]);
    }

    /** The ghosts are exactly the recipe's ingredients, one each: placing them selects the recipe */
    public static boolean exactly(List<ItemStack> ghosts, List<CountedIngredient> ingredients) {
        return ghosts.size() == ingredients.size() && usesAll(ghosts, ingredients);
    }

    /** Tries each free ingredient for ghost {@code index}, then the next ghost; at most 9 of each, so trying all is cheap */
    private static boolean assign(List<ItemStack> ghosts, int index, List<CountedIngredient> ingredients, boolean[] taken) {
        if (index == ghosts.size()) {
            return true;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            if (!taken[i] && ingredients.get(i).ingredient().test(ghosts.get(index))) {
                taken[i] = true;
                if (assign(ghosts, index + 1, ingredients, taken)) {
                    return true;
                }
                taken[i] = false;
            }
        }
        return false;
    }
}
