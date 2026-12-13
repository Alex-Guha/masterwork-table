/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.gametest.RecipeWatchers;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/** {@link RecipeWatchers} on NeoForge: the last mod reload listener, and the first tags-updated listener */
@EventBusSubscriber(modid = MasterworkTable.MODID)
public final class RecipeWatcherHooks {
    private RecipeWatcherHooks() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void addListener(AddReloadListenerEvent event) {
        ReloadableServerResources resources = event.getServerResources();
        RecipeWatchers.loading(resources::getRecipeManager);
        event.addListener((ResourceManagerReloadListener) manager -> RecipeWatchers.reloadListenerRuns());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            RecipeWatchers.tagsUpdated();
        }
    }
}
