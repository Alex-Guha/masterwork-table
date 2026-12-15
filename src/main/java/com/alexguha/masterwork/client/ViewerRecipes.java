/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

//? if >=1.21.11 {
/*import com.alexguha.masterwork.network.RecipeView;
*///?}
import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

/** The table's recipes as the recipe viewers' plugins (JEI, REI) list them */
public final class ViewerRecipes {
    private ViewerRecipes() {
    }

    /**
     * The table's recipes the client knows, in id order, for the recipe viewers (null without a world): before 1.21.2
     * the client's recipe manager's (vanilla sends them all); from then on ours alone send them, with the table's
     * recipe list ({@link ClientRecipes})
     */
    public static @Nullable List<RecipeHolder<MasterworkRecipe>> all() {
        //? if >=1.21.11 {
        /*List<RecipeHolder<MasterworkRecipe>> recipes = new ArrayList<>(ClientRecipes.all().stream().map(RecipeView::recipe).toList());
        *///?} else if >=1.21 {
        if (Minecraft.getInstance().level == null) {
            return null;
        }
        List<RecipeHolder<MasterworkRecipe>> recipes = new ArrayList<>(
            Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get()));
        //?} else {
        /*if (Minecraft.getInstance().level == null) {
            return null;
        }
        List<RecipeHolder<MasterworkRecipe>> recipes = new ArrayList<>(Minecraft.getInstance().level.getRecipeManager()
            .getAllRecipesFor(MasterworkRecipes.TYPE.get()).stream().map(RecipeHolder::of).toList());
        *///?}
        recipes.sort(Comparator.comparing(holder -> Vanilla.id(holder).toString()));
        return recipes;
    }
}
