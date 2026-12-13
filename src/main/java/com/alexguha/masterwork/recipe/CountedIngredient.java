/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;
import com.alexguha.masterwork.platform.Vanilla;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * One ingredient of a Masterwork recipe and how many of it the recipe takes, any count up to 2,147,483,647. In JSON:
 * {@code {"ingredient": {"item": "minecraft:diamond"}, "count": 100000}}; the count defaults to 1.
 */
public record CountedIngredient(Ingredient ingredient, int count) {
    public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Vanilla.NON_EMPTY_INGREDIENT.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
        ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
    ).apply(instance, CountedIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, CountedIngredient::ingredient,
        ByteBufCodecs.VAR_INT, CountedIngredient::count,
        CountedIngredient::new);

    /** The ingredient as a recipe writes it, e.g. {@code {"tag": "c:gems/diamond"}}: to compare and to show it */
    public JsonElement ingredientJson() {
        return Vanilla.NON_EMPTY_INGREDIENT.encodeStart(JsonOps.INSTANCE, ingredient).getOrThrow();
    }
}
