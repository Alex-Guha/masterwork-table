/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rei;

import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * One table recipe in REI: its ingredients in the order of the recipe (each a single item: the counts are drawn by the
 * category) and its result. Made by {@link MasterworkReiPlugin}'s generator from the recipes the client knows each time
 * REI asks, never registered, so recipes that reach the client after REI loaded show too.
 */
final class MasterworkReiDisplay extends BasicDisplay {
    private final RecipeHolder<MasterworkRecipe> holder;

    MasterworkReiDisplay(RecipeHolder<MasterworkRecipe> holder) {
        super(inputs(holder.value()), List.of(EntryIngredients.of(holder.value().resultStack())),
            Optional.of(Vanilla.id(holder)));
        this.holder = holder;
    }

    private static List<EntryIngredient> inputs(MasterworkRecipe recipe) {
        List<EntryIngredient> inputs = new ArrayList<>();
        for (CountedIngredient ingredient : recipe.ingredients()) {
            inputs.add(EntryIngredients.ofIngredient(ingredient.ingredient()));
        }
        return inputs;
    }

    RecipeHolder<MasterworkRecipe> holder() {
        return holder;
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return MasterworkReiPlugin.CATEGORY;
    }

    /**
     * None: REI syncs displays from a server only through a serializer, and ours are made on the client. Abstract in
     * Display from REI 21.11, absent before, so no {@code @Override}
     */
    public DisplaySerializer<? extends me.shedaniel.rei.api.common.display.Display> getSerializer() {
        return null;
    }
}
