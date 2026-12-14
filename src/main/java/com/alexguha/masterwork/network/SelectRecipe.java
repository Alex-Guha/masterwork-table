/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Player to server: select a recipe in the open table (from its list), or none to empty the grid */
public record SelectRecipe(int containerId, Optional<ResourceLocation> recipe) implements CustomPacketPayload {
    public static final Type<SelectRecipe> TYPE =
        new Type<>(Ids.of(MasterworkTable.MODID, "select_recipe"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectRecipe> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, SelectRecipe::containerId,
        ByteBufCodecs.optional(Ids.STREAM_CODEC), SelectRecipe::recipe,
        SelectRecipe::new);

    @Override
    public Type<SelectRecipe> type() {
        return TYPE;
    }
}
