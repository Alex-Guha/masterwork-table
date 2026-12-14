/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import com.google.gson.Gson;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.world.level.storage.loot.Deserializers;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * The codecs of later versions our code names, on 1.20.1, where vanilla reads these from JSON by hand: a recipe's
 * result ({@code ItemStack.STRICT_CODEC}), an ingredient ({@code Ingredient.CODEC_NONEMPTY}), a stack that may be
 * empty ({@code ItemStack.OPTIONAL_CODEC})
 */
public final class Codecs {
    private Codecs() {
    }

    /** A codec over 1.20.1's JSON reader and writer of a type */
    public static <T> Codec<T> json(Function<JsonElement, T> read, Function<T, JsonElement> write) {
        return new Codec<>() {
            @Override
            public <O> DataResult<Pair<T, O>> decode(DynamicOps<O> ops, O input) {
                try {
                    return DataResult.success(Pair.of(read.apply(ops.convertTo(JsonOps.INSTANCE, input)), ops.empty()));
                } catch (RuntimeException e) {
                    return DataResult.error(() -> e.getMessage() == null ? e.toString() : e.getMessage());
                }
            }

            @Override
            public <O> DataResult<O> encode(T value, DynamicOps<O> ops, O prefix) {
                return DataResult.success(JsonOps.INSTANCE.convertTo(ops, write.apply(value)));
            }
        };
    }

    /**
     * A recipe's result: {@code {"id": "a:b", "count": 2}} as later versions write it, or {@code {"item": "a:b",
     * "count": 2, "nbt": ...}} as 1.20.1 does; components are later versions' only
     */
    public static final Codec<ItemStack> RECIPE_RESULT = json(json -> {
        JsonObject object = json.getAsJsonObject().deepCopy();
        if (object.has("components")) {
            throw new JsonParseException("Item components need Minecraft 1.20.5 or later: on 1.20.1 give \"nbt\"");
        }
        if (object.has("id") && !object.has("item")) {
            object.add("item", object.remove("id"));
        }
        ItemStack stack = CraftingHelper.getItemStack(object, true, true);
        if (stack.getCount() > stack.getMaxStackSize()) {
            throw new JsonParseException("Item stack with stack size of " + stack.getCount()
                + " was larger than maximum: " + stack.getMaxStackSize());
        }
        return stack;
    }, stack -> {
        JsonObject object = new JsonObject();
        object.addProperty("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        object.addProperty("count", stack.getCount());
        if (stack.getTag() != null) {
            object.addProperty("nbt", stack.getTag().toString());
        }
        return object;
    });

    /** An ingredient that lists at least one item, read by 1.20.1's own reader (Forge's ingredient types included) */
    public static final Codec<Ingredient> INGREDIENT = json(json -> Ingredient.fromJson(json, false), Ingredient::toJson);

    /** A stack in saved data, the empty one included (1.20.1's own form: {@code id}, {@code Count}, {@code tag}) */
    public static final Codec<ItemStack> OPTIONAL_ITEM_STACK = ItemStack.CODEC;

    private static final Gson CONDITIONS = Deserializers.createConditionSerializer().create();

    /**
     * A predicate on the player ({@code EntityPredicate.ADVANCEMENT_CODEC} from 1.20.2): an entity predicate's object, or
     * a list of loot conditions, read as 1.20.1's triggers read their {@code player}
     */
    public static final Codec<ContextAwarePredicate> PLAYER_PREDICATE = json(json -> json.isJsonArray()
        ? ContextAwarePredicate.create(CONDITIONS.fromJson(json, LootItemCondition[].class))
        : EntityPredicate.wrap(EntityPredicate.fromJson(json)),
        predicate -> predicate.toJson(SerializationContext.INSTANCE));

    /**
     * An optional field that fails when present but wrong, as {@code optionalFieldOf} does from 1.20.5; 1.20.1's
     * takes a broken value as absent, which would drop a recipe's misspelt requirements without a word
     */
    public static <A> MapCodec<Optional<A>> strict(Codec<A> codec, String name) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.of(ops.createString(name));
            }

            @Override
            public <T> DataResult<Optional<A>> decode(DynamicOps<T> ops, MapLike<T> input) {
                T value = input.get(name);
                return value == null ? DataResult.success(Optional.empty()) : codec.parse(ops, value).map(Optional::of);
            }

            @Override
            public <T> RecordBuilder<T> encode(Optional<A> value, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                return value.isPresent() ? prefix.add(name, codec.encodeStart(ops, value.get())) : prefix;
            }
        };
    }

    public static <A> MapCodec<A> strict(Codec<A> codec, String name, A defaultValue) {
        return strict(codec, name).xmap(value -> value.orElse(defaultValue),
            value -> Objects.equals(value, defaultValue) ? Optional.empty() : Optional.of(value));
    }
}
