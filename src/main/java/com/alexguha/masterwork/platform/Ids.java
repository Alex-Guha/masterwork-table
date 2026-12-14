/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.platform;

//? if <1.21 {
/*import com.alexguha.masterwork.legacy.RegistryFriendlyByteBuf;
import com.alexguha.masterwork.legacy.StreamCodec;
*///?} else {
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
//?}
import net.minecraft.resources.ResourceLocation;

/**
 * {@code ResourceLocation}'s factories, which 1.21 added (1.20.1 has its constructors), in one place: a Stonecutter
 * replacement for them would overlap the {@code ResourceLocation} rename of 1.21.11 (the longest match wins)
 */
public final class Ids {
    //? if <1.21 {
    /*public static final StreamCodec<RegistryFriendlyByteBuf, ResourceLocation> STREAM_CODEC =
        com.alexguha.masterwork.legacy.ByteBufCodecs.RESOURCE_LOCATION;
    *///?} else {
    public static final StreamCodec<ByteBuf, ResourceLocation> STREAM_CODEC = ResourceLocation.STREAM_CODEC;
    //?}

    private Ids() {
    }

    public static ResourceLocation of(String namespace, String path) {
        //? if <1.21 {
        /*return new ResourceLocation(namespace, path);
        *///?} else {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?}
    }

    /** An id written {@code namespace:path}, {@code minecraft:} when it names none; throws on a malformed one */
    public static ResourceLocation parse(String id) {
        //? if <1.21 {
        /*return new ResourceLocation(id);
        *///?} else {
        return ResourceLocation.parse(id);
        //?}
    }

    /** One of vanilla's ids */
    public static ResourceLocation vanilla(String path) {
        //? if <1.21 {
        /*return new ResourceLocation(ResourceLocation.DEFAULT_NAMESPACE, path);
        *///?} else {
        return ResourceLocation.withDefaultNamespace(path);
        //?}
    }
}
