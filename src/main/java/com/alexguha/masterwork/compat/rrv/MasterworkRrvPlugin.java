/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rrv;

import com.alexguha.masterwork.client.ClientRecipes;
import com.alexguha.masterwork.client.ViewerRecipes;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.mojang.logging.LogUtils;
import cc.cassian.rrv.api.ReliableRecipeViewerClientPlugin;
import cc.cassian.rrv.api.recipe.ItemView;
import cc.cassian.rrv.client.recipe.ClientRecipeCache;
import cc.cassian.rrv.client.recipe.InternalRecipeManager;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.slf4j.Logger;

/**
 * Our RRV plugin (client only: Fabric's {@code rrv_client} entrypoint; on NeoForge the {@code rrv_client} key of our
 * mods.toml entry). Our recipes reach the client through our own payload, which RRV doesn't watch: RRV builds its list
 * only when a recipe sync comes, so without RRV on the server it would never ask our provider. So when our list
 * arrives or changes, RRV's list is rebuilt, through its own (internal) cache, keeping its "recipes synced" state as
 * it was so its fallback for vanilla's recipes still works.
 */
public final class MasterworkRrvPlugin implements ReliableRecipeViewerClientPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean rebuildFailed;

    @Override
    public void onIntegrationInitialize() {
        ItemView.addClientRecipeProvider(recipes -> {
            List<RecipeHolder<MasterworkRecipe>> ours = ViewerRecipes.all();
            if (ours != null) {
                ours.forEach(holder -> recipes.add(new MasterworkRrvRecipe(holder)));
            }
        });
        ClientRecipes.onChange(MasterworkRrvPlugin::rebuild);
    }

    private static void rebuild() {
        if (rebuildFailed) {
            return;
        }
        try {
            boolean synced = InternalRecipeManager.INSTANCE.isRecipesSynced();
            ClientRecipeCache.INSTANCE.buildRecipeCache(true);
            InternalRecipeManager.INSTANCE.setRecipesSynced(synced);
        } catch (LinkageError | RuntimeException e) {
            // RRV's cache is not its API: another RRV build may have changed it. Our recipes then show only when RRV
            // rebuilds its list itself (a recipe sync, its own fallback)
            rebuildFailed = true;
            LOGGER.error("Could not rebuild RRV's recipe list; the table's recipes show in RRV only after it rebuilds it", e);
        }
    }
}
