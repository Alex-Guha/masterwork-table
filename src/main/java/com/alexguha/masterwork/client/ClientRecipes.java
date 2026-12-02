/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.network.RecipeView;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** The Masterwork recipes as the server last sent them, for the table's screen (and JEI, later) */
public final class ClientRecipes {
    private static List<RecipeView> recipes = List.of();

    private ClientRecipes() {
    }

    public static List<RecipeView> all() {
        return recipes;
    }

    public static Optional<RecipeView> byId(ResourceLocation id) {
        return recipes.stream().filter(recipe -> recipe.id().equals(id)).findFirst();
    }

    static void set(List<RecipeView> received) {
        recipes = List.copyOf(received);
    }
}
