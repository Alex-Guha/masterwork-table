/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * Looks at the recipes where other mods take their copy (test scaffolding): a reload listener of another mod (as
 * Replication values items from recipes), and the first listener of the tags-updated event (as mods cache recipes when
 * tags are bound). Each records whether vanilla's diamond sword recipe, which a test recipe makes exclusive, was there.
 */
@EventBusSubscriber(modid = MasterworkTable.MODID)
public final class RecipeWatchers {
    private static final ResourceLocation SWORD = ResourceLocation.withDefaultNamespace("diamond_sword");
    static volatile Boolean swordSeenByReloadListener;
    static volatile Boolean swordSeenWhenTagsUpdated;
    private static volatile ReloadableServerResources loading;

    private RecipeWatchers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void addListener(AddReloadListenerEvent event) {
        ReloadableServerResources resources = event.getServerResources();
        loading = resources;
        event.addListener((ResourceManagerReloadListener) manager ->
            swordSeenByReloadListener = resources.getRecipeManager().byKey(SWORD).isPresent());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD && loading != null) {
            swordSeenWhenTagsUpdated = loading.getRecipeManager().byKey(SWORD).isPresent();
        }
    }
}
