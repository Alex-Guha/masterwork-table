/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.fabric;

import com.alexguha.masterwork.fabric.MasterworkFabric;
import com.alexguha.masterwork.gametest.RecipeWatchers;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The GameTest mod's own entry point on Fabric (test scaffolding): {@link RecipeWatchers}' hooks. The manager of the
 * load under way comes from our own recipes-loaded call (registered after the mod's, so it runs after exclusivity's
 * early pass); a mod reload listener runs after vanilla's, and the tags-loaded event after tags are bound.
 */
public final class FabricTestHooks implements ModInitializer {
    @Override
    public void onInitialize() {
        // the platform itself: this entry point may run before the mod's own (RecipeWatchers reads the manager later)
        MasterworkFabric.platform().onRecipesLoaded((recipes, registries) -> RecipeWatchers.loading(() -> recipes));
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return ResourceLocation.fromNamespaceAndPath("masterwork_gametest", "recipe_watcher");
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                RecipeWatchers.reloadListenerRuns();
            }
        });
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if (!client) {
                RecipeWatchers.tagsUpdated();
            }
        });
    }
}
