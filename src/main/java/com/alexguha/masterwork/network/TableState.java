/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.MasterworkTable;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to a player with the table's menu open, about once a second and after each change: the recipe selected, how
 * many of each of its ingredients the player can draw (in the recipe's order), which recipes they may not craft yet, and
 * which they could craft now (not locked, and enough of everything).
 */
public record TableState(int containerId, Optional<ResourceLocation> selected, List<Long> available,
                         Set<ResourceLocation> locked, Set<ResourceLocation> craftable) implements CustomPacketPayload {
    public static final TableState NONE = new TableState(-1, Optional.empty(), List.of(), Set.of(), Set.of());
    public static final Type<TableState> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "table_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TableState> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, TableState::containerId,
        ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), TableState::selected,
        ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), TableState::available,
        ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)), TableState::locked,
        ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)), TableState::craftable,
        TableState::new);

    @Override
    public Type<TableState> type() {
        return TYPE;
    }
}
