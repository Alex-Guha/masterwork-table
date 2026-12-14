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

/** Player to server: the Craft button of the open table. The server checks everything again itself. */
public record CraftRecipe(int containerId) implements CustomPacketPayload {
    public static final Type<CraftRecipe> TYPE =
        new Type<>(Ids.of(MasterworkTable.MODID, "craft"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CraftRecipe> STREAM_CODEC =
        ByteBufCodecs.VAR_INT.map(CraftRecipe::new, CraftRecipe::containerId).cast();

    @Override
    public Type<CraftRecipe> type() {
        return TYPE;
    }
}
