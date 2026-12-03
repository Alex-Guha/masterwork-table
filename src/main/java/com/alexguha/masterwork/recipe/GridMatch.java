/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import java.util.ArrayList;
import java.util.Arrays;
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

    /**
     * The grid's cell (0 to 8) whose ghost stands for each ingredient, in the recipe's order: where that ingredient's
     * draw-in lands. An ingredient without a ghost of its own (the ghosts don't fit the recipe) gets a free cell.
     */
    public static int[] cells(List<ItemStack> grid, List<CountedIngredient> ingredients) {
        List<ItemStack> ghosts = new ArrayList<>();
        List<Integer> ghostCells = new ArrayList<>();
        for (int cell = 0; cell < grid.size(); cell++) {
            if (!grid.get(cell).isEmpty()) {
                ghosts.add(grid.get(cell));
                ghostCells.add(cell);
            }
        }
        int[] ingredientOf = new int[ghosts.size()];
        boolean[] taken = new boolean[ingredients.size()];
        int[] cells = new int[ingredients.size()];
        Arrays.fill(cells, -1);
        if (ghosts.size() <= ingredients.size() && assign(ghosts, 0, ingredients, taken, ingredientOf)) {
            for (int ghost = 0; ghost < ghosts.size(); ghost++) {
                cells[ingredientOf[ghost]] = ghostCells.get(ghost);
            }
        }
        int free = 0;
        for (int i = 0; i < cells.length; i++) {
            while (cells[i] < 0) {
                int cell = free++ % grid.size();
                if (grid.get(cell).isEmpty() || free > grid.size()) {
                    cells[i] = cell;
                }
            }
        }
        return cells;
    }

    private static boolean assign(List<ItemStack> ghosts, int index, List<CountedIngredient> ingredients, boolean[] taken) {
        return assign(ghosts, index, ingredients, taken, new int[ghosts.size()]);
    }

    /**
     * Tries each free ingredient for ghost {@code index}, then the next ghost, noting which ingredient each ghost got;
     * at most 9 of each, so trying all is cheap
     */
    private static boolean assign(List<ItemStack> ghosts, int index, List<CountedIngredient> ingredients, boolean[] taken,
                                  int[] ingredientOf) {
        if (index == ghosts.size()) {
            return true;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            if (!taken[i] && ingredients.get(i).ingredient().test(ghosts.get(index))) {
                taken[i] = true;
                ingredientOf[index] = i;
                if (assign(ghosts, index + 1, ingredients, taken, ingredientOf)) {
                    return true;
                }
                taken[i] = false;
            }
        }
        return false;
    }
}
