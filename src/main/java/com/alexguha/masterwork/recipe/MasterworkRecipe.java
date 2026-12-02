/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe the Masterwork Table crafts: up to nine counted ingredients, drawn from storage around the table, and a
 * result. In JSON:
 * <pre>
 * {"type": "masterwork:crafting",
 *  "ingredients": [{"ingredient": {"item": "minecraft:diamond"}, "count": 100000}],
 *  "result": {"id": "minecraft:beacon"}}
 * </pre>
 * The table does its own counting and matching, so vanilla's crafting methods ({@link #matches}) never match.
 */
public record MasterworkRecipe(List<CountedIngredient> ingredients, ItemStack result) implements Recipe<RecipeInput> {
    /** One ingredient per cell of the table's 3×3 grid */
    public static final int MAX_INGREDIENTS = 9;

    public static final MapCodec<MasterworkRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        CountedIngredient.CODEC.listOf().validate(MasterworkRecipe::checkIngredients).fieldOf("ingredients")
            .forGetter(MasterworkRecipe::ingredients),
        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MasterworkRecipe::result)
    ).apply(instance, MasterworkRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MasterworkRecipe> STREAM_CODEC = StreamCodec.composite(
        CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), MasterworkRecipe::ingredients,
        ItemStack.STREAM_CODEC, MasterworkRecipe::result,
        MasterworkRecipe::new);

    /**
     * The load errors a pack maker sees in the log, naming what to change. When an entry fails to load, the list
     * codec reports it and passes on the entries that did load, so these checks see only those.
     */
    private static DataResult<List<CountedIngredient>> checkIngredients(List<CountedIngredient> ingredients) {
        if (ingredients.isEmpty()) {
            return DataResult.error(() -> "A Masterwork recipe needs at least one ingredient that loads");
        }
        if (ingredients.size() > MAX_INGREDIENTS) {
            return DataResult.error(() -> "A Masterwork recipe takes at most " + MAX_INGREDIENTS
                + " ingredients, one per cell of the table's grid; this one lists " + ingredients.size());
        }
        Set<JsonElement> seen = new HashSet<>();
        for (CountedIngredient ingredient : ingredients) {
            JsonElement json = ingredient.ingredientJson();
            if (!seen.add(json)) {
                return DataResult.error(() -> "Ingredient " + json + " is listed twice: combine the counts into one entry");
            }
        }
        return DataResult.success(ingredients);
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    /** Keeps the recipe out of the vanilla recipe book, which has no place for it */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MasterworkRecipes.SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MasterworkRecipes.TYPE.get();
    }

    /** Reads and writes the recipe: from datapack JSON on the server, and over the network to each player */
    public static final class Serializer implements RecipeSerializer<MasterworkRecipe> {
        @Override
        public MapCodec<MasterworkRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MasterworkRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
