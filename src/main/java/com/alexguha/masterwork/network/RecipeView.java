/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.network;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.List;
import java.util.Optional;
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
public record RecipeView(ResourceLocation id, List<CountedIngredient> ingredients, List<Integer> cells,
                         ItemStack result, List<Component> requirements, int xpCost, int copyIngredient) {
    private static final StreamCodec<RegistryFriendlyByteBuf, List<CountedIngredient>> INGREDIENTS =
        CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<io.netty.buffer.ByteBuf, List<Integer>> CELLS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> LINES =
        ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list());
    /** Written field by field: more fields than vanilla's composite takes on 1.21.1 */
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeView> STREAM_CODEC = StreamCodec.of(
        (buf, view) -> {
            Ids.STREAM_CODEC.encode(buf, view.id());
            INGREDIENTS.encode(buf, view.ingredients());
            CELLS.encode(buf, view.cells());
            ItemStack.STREAM_CODEC.encode(buf, view.result());
            LINES.encode(buf, view.requirements());
            ByteBufCodecs.VAR_INT.encode(buf, view.xpCost());
            ByteBufCodecs.VAR_INT.encode(buf, view.copyIngredient());
        },
        buf -> new RecipeView(Ids.STREAM_CODEC.decode(buf), INGREDIENTS.decode(buf), CELLS.decode(buf),
            ItemStack.STREAM_CODEC.decode(buf), LINES.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
            ByteBufCodecs.VAR_INT.decode(buf)));

    public static RecipeView of(RecipeHolder<MasterworkRecipe> holder, MinecraftServer server) {
        MasterworkRecipe recipe = holder.value();
        return new RecipeView(Vanilla.id(holder), recipe.ingredients(), recipe.cells(), recipe.resultStack(),
            recipe.describeRequirements(server), recipe.xpCost(), recipe.copyIngredient());
    }

    /**
     * The recipe as the client can know it, for recipe viewers: its layout, result and costs, no requirements (they
     * never leave the server; the view's lines describe them)
     */
    public RecipeHolder<MasterworkRecipe> recipe() {
        Optional<Integer> copyFrom = copyIngredient >= 0 ? Optional.of(cells.get(copyIngredient)) : Optional.empty();
        //? if >=26.1 {
        /*return Vanilla.holder(id, new MasterworkRecipe(ingredients, cells,
            net.minecraft.world.item.ItemStackTemplate.fromStack(result), List.of(), Optional.empty(), true, xpCost, copyFrom));
        *///?} else if >=1.21 {
        return Vanilla.holder(id, new MasterworkRecipe(ingredients, cells, result, List.of(), Optional.empty(), true, xpCost,
            copyFrom));
        //?} else {
        /*return Vanilla.holder(id, new MasterworkRecipe(ingredients, cells, result, List.of(), Optional.empty(), true, xpCost,
            copyFrom, id));
        *///?}
    }
}
