/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Player to server: set a ghost of {@code item} in a cell of the open table's grid, as a click with the item would,
 * for an item the player doesn't hold (dragged from a recipe viewer's list). A ghost is no item, so any item may be named.
 */
public record PlaceGhost(int containerId, int cell, ItemStack item) implements CustomPacketPayload {
    public static final Type<PlaceGhost> TYPE =
        new Type<>(Ids.of(MasterworkTable.MODID, "place_ghost"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlaceGhost> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PlaceGhost::containerId,
        ByteBufCodecs.VAR_INT, PlaceGhost::cell,
        ItemStack.STREAM_CODEC, PlaceGhost::item,
        PlaceGhost::new);

    @Override
    public Type<PlaceGhost> type() {
        return TYPE;
    }
}
