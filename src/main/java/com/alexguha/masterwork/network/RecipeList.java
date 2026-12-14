/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to player, at login and after /reload: every Masterwork recipe, sorted by id */
public record RecipeList(List<RecipeView> recipes) implements CustomPacketPayload {
    public static final Type<RecipeList> TYPE =
        new Type<>(Ids.of(MasterworkTable.MODID, "recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeList> STREAM_CODEC =
        RecipeView.STREAM_CODEC.apply(ByteBufCodecs.list()).map(RecipeList::new, RecipeList::recipes);

    @Override
    public Type<RecipeList> type() {
        return TYPE;
    }
}
