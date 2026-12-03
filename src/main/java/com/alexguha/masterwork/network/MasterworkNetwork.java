/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** The mod's payloads, and when the server sends them */
public final class MasterworkNetwork {
    private MasterworkNetwork() {
    }

    public static void register(Platform platform) {
        platform.registerClientbound(RecipeList.TYPE, RecipeList.STREAM_CODEC,
            payload -> MasterworkTable.clientHooks().recipesReceived(payload));
        platform.registerClientbound(TableState.TYPE, TableState.STREAM_CODEC,
            payload -> MasterworkTable.clientHooks().tableStateReceived(payload));
        platform.registerClientbound(GridState.TYPE, GridState.STREAM_CODEC,
            payload -> MasterworkTable.clientHooks().gridStateReceived(payload));
        platform.registerClientbound(DrawIn.TYPE, DrawIn.STREAM_CODEC,
            payload -> MasterworkTable.clientHooks().drawInReceived(payload));
        platform.registerServerbound(SelectRecipe.TYPE, SelectRecipe.STREAM_CODEC, (payload, player) -> {
            MasterworkMenu menu = openTable(player, payload.containerId());
            if (menu != null) {
                menu.select(player, payload.recipe());
            }
        });
        platform.registerServerbound(CraftRecipe.TYPE, CraftRecipe.STREAM_CODEC, (payload, player) -> {
            MasterworkMenu menu = openTable(player, payload.containerId());
            if (menu != null) {
                menu.craft(player);
            }
        });
        platform.onDataSentToPlayers(MasterworkNetwork::sendRecipes);
    }

    /** The table menu the player has open, if it is the one the payload names and still in reach */
    private static MasterworkMenu openTable(ServerPlayer player, int containerId) {
        if (player.containerMenu instanceof MasterworkMenu menu && menu.containerId == containerId
                && menu.stillValid(player) && !player.isSpectator()) {
            return menu;
        }
        return null;
    }

    private static void sendRecipes(ServerPlayer player) {
        List<RecipeView> recipes = player.server.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get())
            .stream()
            .sorted(Comparator.comparing(holder -> holder.id().toString()))
            .map(holder -> RecipeView.of(holder, player.server))
            .toList();
        MasterworkTable.platform().sendToPlayer(player, new RecipeList(recipes));
    }
}
