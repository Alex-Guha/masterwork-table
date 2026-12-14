/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to a player near a table with a recipe selected, when it changes: which cells of the table's grid show an
 * ingredient this player has enough of (bit {@code n} for cell {@code n}), so that those float above the table's top.
 */
public record GridState(BlockPos table, int readyCells) implements CustomPacketPayload {
    public static final Type<GridState> TYPE = new Type<>(Ids.of(MasterworkTable.MODID, "grid_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GridState> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, GridState::table,
        ByteBufCodecs.VAR_INT, GridState::readyCells,
        GridState::new);

    @Override
    public Type<GridState> type() {
        return TYPE;
    }
}
