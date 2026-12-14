/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Vanilla's {@code ByteBufCodecs} (1.20.5), as far as we use it, and the {@code STREAM_CODEC}s of vanilla's classes our
 * code names ({@code ItemStack.STREAM_CODEC} is {@link #ITEM_STACK} here), written with 1.20.1's buffer methods
 */
public final class ByteBufCodecs {
    private ByteBufCodecs() {
    }

    private static FriendlyByteBuf friendly(ByteBuf buf) {
        return buf instanceof FriendlyByteBuf friendly ? friendly : new FriendlyByteBuf(buf);
    }

    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of(
        (buf, value) -> friendly(buf).writeVarInt(value), buf -> friendly(buf).readVarInt());
    public static final StreamCodec<ByteBuf, Long> VAR_LONG = StreamCodec.of(
        (buf, value) -> friendly(buf).writeVarLong(value), buf -> friendly(buf).readVarLong());
    public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> ITEM_STACK =
        StreamCodec.of(FriendlyByteBuf::writeItem, FriendlyByteBuf::readItem);
    /** 1.20.1's item encoding takes the empty stack too */
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> OPTIONAL_ITEM_STACK = ITEM_STACK;
    public static final StreamCodec<RegistryFriendlyByteBuf, ResourceLocation> RESOURCE_LOCATION =
        StreamCodec.of(FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::readResourceLocation);
    public static final StreamCodec<RegistryFriendlyByteBuf, BlockPos> BLOCK_POS =
        StreamCodec.of(FriendlyByteBuf::writeBlockPos, FriendlyByteBuf::readBlockPos);
    public static final StreamCodec<RegistryFriendlyByteBuf, Ingredient> INGREDIENT =
        StreamCodec.of((buf, ingredient) -> ingredient.toNetwork(buf), Ingredient::fromNetwork);

    public static <B extends ByteBuf, V> StreamCodec<B, Optional<V>> optional(StreamCodec<? super B, V> codec) {
        return StreamCodec.of((buf, value) -> {
            buf.writeBoolean(value.isPresent());
            value.ifPresent(present -> codec.encode(buf, present));
        }, buf -> buf.readBoolean() ? Optional.of(codec.decode(buf)) : Optional.empty());
    }

    public static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec.CodecOperation<B, V, C> collection(
            IntFunction<C> factory) {
        return codec -> collection(factory, codec, Integer.MAX_VALUE);
    }

    public static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
        return codec -> collection(ArrayList::new, codec, Integer.MAX_VALUE);
    }

    public static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list(int max) {
        return codec -> collection(ArrayList::new, codec, max);
    }

    private static <B extends ByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(
            IntFunction<C> factory, StreamCodec<? super B, V> codec, int max) {
        return StreamCodec.of((buf, values) -> {
            if (values.size() > max) {
                throw new DecoderException(values.size() + " elements, more than the " + max + " allowed");
            }
            VAR_INT.encode(buf, values.size());
            values.forEach(value -> codec.encode(buf, value));
        }, buf -> {
            int size = VAR_INT.decode(buf);
            if (size > max) {
                throw new DecoderException(size + " elements, more than the " + max + " allowed");
            }
            C values = factory.apply(Math.min(size, 65536));
            for (int i = 0; i < size; i++) {
                values.add(codec.decode(buf));
            }
            return values;
        });
    }
}
