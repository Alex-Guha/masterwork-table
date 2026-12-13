/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.alexguha.masterwork.platform.Vanilla;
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
        platform.registerClientbound(LockedRecipes.TYPE, LockedRecipes.STREAM_CODEC,
            payload -> MasterworkTable.clientHooks().lockedReceived(payload));
        platform.registerClientbound(DrawIn.TYPE, DrawIn.STREAM_CODEC,
            payload -> MasterworkTable.clientHooks().drawInReceived(payload));
        platform.registerServerbound(SelectRecipe.TYPE, SelectRecipe.STREAM_CODEC, (payload, player) -> {
            MasterworkMenu menu = openTable(player, payload.containerId());
            if (menu != null) {
                menu.select(player, payload.recipe());
            }
        });
        platform.registerServerbound(PlaceGhost.TYPE, PlaceGhost.STREAM_CODEC, (payload, player) -> {
            MasterworkMenu menu = openTable(player, payload.containerId());
            if (menu != null) {
                menu.placeGhost(payload.cell(), payload.item());
            }
        });
        platform.registerServerbound(CraftRecipe.TYPE, CraftRecipe.STREAM_CODEC, (payload, player) -> {
            MasterworkMenu menu = openTable(player, payload.containerId());
            if (menu != null) {
                menu.craft(player);
            }
        });
        platform.onDataSentToPlayers(player -> {
            sendRecipes(player);
            LockedRecipes.send(player);
        });
        platform.onServerTick(LockedRecipes::tick);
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
        List<RecipeView> recipes = Vanilla.masterworkRecipes(Vanilla.server(player))
            .stream()
            .sorted(Comparator.comparing(holder -> Vanilla.id(holder).toString()))
            .map(holder -> RecipeView.of(holder, Vanilla.server(player)))
            .toList();
        MasterworkTable.platform().sendToPlayer(player, new RecipeList(recipes));
    }
}
