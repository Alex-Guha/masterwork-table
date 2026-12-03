/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Server to one player: the Masterwork recipes whose requirements they don't meet. Requirements are tested on the server
 * only, so recipe viewers learn from this which recipes are locked for the player, with the table closed. Sent with the
 * recipe list, then whenever the set changes (checked once a second: advancements, levels, statistics and dimension all
 * move it).
 */
public record LockedRecipes(List<ResourceLocation> locked) implements CustomPacketPayload {
    public static final Type<LockedRecipes> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "locked_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LockedRecipes> STREAM_CODEC =
        ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()).map(LockedRecipes::new, LockedRecipes::locked).cast();

    private static final int CHECK_EVERY = 20;
    /** What each player was last sent */
    private static final Map<ServerPlayer, List<ResourceLocation>> SENT = new WeakHashMap<>();

    /** The recipes {@code player} can't craft yet, in id order */
    public static List<ResourceLocation> of(ServerPlayer player) {
        return player.server.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get()).stream()
            .filter(holder -> !holder.value().requirementsMet(player))
            .map(RecipeHolder::id)
            .sorted(Comparator.comparing(ResourceLocation::toString))
            .toList();
    }

    /** Sends the player their locked recipes, as with a new recipe list */
    static void send(ServerPlayer player) {
        List<ResourceLocation> locked = of(player);
        SENT.put(player, locked);
        MasterworkTable.platform().sendToPlayer(player, new LockedRecipes(locked));
    }

    /** Each second, sends the players whose locked recipes changed */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_EVERY != 0) {
            return;
        }
        boolean anyRequirements = server.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get()).stream()
            .anyMatch(holder -> !holder.value().requirements().isEmpty());
        if (!anyRequirements) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<ResourceLocation> locked = of(player);
            if (!locked.equals(SENT.get(player))) {
                SENT.put(player, locked);
                MasterworkTable.platform().sendToPlayer(player, new LockedRecipes(locked));
            }
        }
    }

    @Override
    public Type<LockedRecipes> type() {
        return TYPE;
    }
}
