/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.Codec;
import net.minecraft.util.ExtraCodecs;

/** Vanilla's {@code ComponentSerialization} (1.20.3), as far as we use it: a text component in JSON and on the wire */
public final class ComponentSerialization {
    public static final Codec<Component> CODEC = ExtraCodecs.COMPONENT;
    public static final StreamCodec<RegistryFriendlyByteBuf, Component> STREAM_CODEC =
        StreamCodec.of(FriendlyByteBuf::writeComponent, FriendlyByteBuf::readComponent);

    private ComponentSerialization() {
    }
}
