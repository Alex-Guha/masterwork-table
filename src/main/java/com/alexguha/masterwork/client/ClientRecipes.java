/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.network.RecipeView;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;

/** The Masterwork recipes as the server last sent them, for the table's screen (and JEI, later) */
public final class ClientRecipes {
    private static List<RecipeView> recipes = List.of();
    private static Map<ResourceLocation, RecipeView> byId = Map.of();
    private static Set<ResourceLocation> locked = Set.of();

    private ClientRecipes() {
    }

    public static List<RecipeView> all() {
        return recipes;
    }

    public static Optional<RecipeView> byId(ResourceLocation id) {
        return Optional.ofNullable(byId.get(id));
    }

    static void set(List<RecipeView> received) {
        recipes = List.copyOf(received);
        byId = recipes.stream().collect(Collectors.toUnmodifiableMap(RecipeView::id, recipe -> recipe, (first, second) -> first));
    }

    /** Whether the player doesn't meet the recipe's requirements yet, as the server last said */
    public static boolean locked(ResourceLocation id) {
        return locked.contains(id);
    }

    static void setLocked(List<ResourceLocation> received) {
        locked = Set.copyOf(received);
    }
}
