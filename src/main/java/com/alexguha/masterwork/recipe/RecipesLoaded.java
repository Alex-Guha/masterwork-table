/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Right after the recipe manager takes the loaded recipes (startup and every /reload), before any mod's reload listener
 * runs: a mixin at the end of {@code RecipeManager.apply} ({@code mixin.RecipeManagerMixin}), the same on every loader;
 * from 26.1, when recipes are a registry's elements, at the end of {@code ReloadableServerResources}' constructor, which
 * makes the manager. Item tags aren't bound yet (nor, from 26.1, items' components).
 */
public final class RecipesLoaded {
    private static final List<BiConsumer<RecipeManager, HolderLookup.Provider>> LISTENERS = new CopyOnWriteArrayList<>();

    private RecipesLoaded() {
    }

    public static void listen(BiConsumer<RecipeManager, HolderLookup.Provider> listener) {
        LISTENERS.add(listener);
    }

    public static void fire(RecipeManager recipes, HolderLookup.Provider registries) {
        LISTENERS.forEach(listener -> listener.accept(recipes, registries));
    }
}
