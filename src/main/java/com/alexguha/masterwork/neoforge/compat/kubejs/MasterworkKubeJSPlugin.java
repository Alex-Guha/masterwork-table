/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.compat.kubejs;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;

/**
 * KubeJS: the {@code masterwork:cell} component, which the recipe schema
 * ({@code data/masterwork/kubejs/recipe_schema/crafting.json}) uses for the grid's cells. Listed in
 * {@code kubejs.plugins.txt}, loaded only when KubeJS runs.
 */
public class MasterworkKubeJSPlugin implements KubeJSPlugin {
    @Override
    public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
        registry.register(CellComponent.TYPE);
    }
}
