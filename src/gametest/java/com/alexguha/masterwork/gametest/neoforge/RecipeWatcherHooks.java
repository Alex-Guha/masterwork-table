/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.gametest.RecipeWatchers;
import com.alexguha.masterwork.recipe.RecipesLoaded;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
//? if >=1.21.11 {
/*import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.resource.VanillaServerListeners;
*///?} else {
import net.neoforged.neoforge.event.AddReloadListenerEvent;
//?}

/**
 * {@link RecipeWatchers} on NeoForge: the manager of the load under way from our recipes-loaded hook, a mod reload
 * listener after the recipes', and the first tags-updated listener
 */
@EventBusSubscriber(modid = MasterworkTable.MODID)
public final class RecipeWatcherHooks {
    static {
        RecipesLoaded.listen((recipes, registries) -> RecipeWatchers.loading(() -> recipes));
    }

    private RecipeWatcherHooks() {
    }

    //? if >=26.1 {
    /*// recipes are a registry from 26.1, loaded before every reload listener
    @SubscribeEvent
    public static void addListener(AddServerReloadListenersEvent event) {
        event.addListener(MasterworkTable.id("test_recipe_watcher"),
            (ResourceManagerReloadListener) manager -> RecipeWatchers.reloadListenerRuns());
    }
    *///?} else if >=1.21.11 {
    /*@SubscribeEvent
    public static void addListener(AddServerReloadListenersEvent event) {
        var id = MasterworkTable.id("test_recipe_watcher");
        event.addListener(id, (ResourceManagerReloadListener) manager -> RecipeWatchers.reloadListenerRuns());
        event.addDependency(VanillaServerListeners.RECIPES, id);
    }
    *///?} else {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void addListener(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) manager -> RecipeWatchers.reloadListenerRuns());
    }
    //?}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tagsUpdated(TagsUpdatedEvent event) {
        //? if >=26.1 {
        /*if (event instanceof TagsUpdatedEvent.ServerDataLoad) {
        *///?} else {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
        //?}
            RecipeWatchers.tagsUpdated();
        }
    }
}
