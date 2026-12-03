/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** What a player is told of a recipe: never its requirements themselves, only the lines describing them */
public record RecipeView(ResourceLocation id, List<CountedIngredient> ingredients, ItemStack result,
                         List<Component> requirements, int xpCost, int copyIngredient) {
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeView> STREAM_CODEC = StreamCodec.composite(
        ResourceLocation.STREAM_CODEC, RecipeView::id,
        CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), RecipeView::ingredients,
        ItemStack.STREAM_CODEC, RecipeView::result,
        ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), RecipeView::requirements,
        ByteBufCodecs.VAR_INT, RecipeView::xpCost,
        ByteBufCodecs.VAR_INT, RecipeView::copyIngredient,
        RecipeView::new);

    public static RecipeView of(RecipeHolder<MasterworkRecipe> holder, MinecraftServer server) {
        MasterworkRecipe recipe = holder.value();
        return new RecipeView(holder.id(), recipe.ingredients(), recipe.result(), recipe.describeRequirements(server),
            recipe.xpCost(), recipe.copyIngredient());
    }
}
