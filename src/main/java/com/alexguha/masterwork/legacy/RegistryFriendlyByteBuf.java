/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

/** Vanilla's {@code RegistryFriendlyByteBuf} (1.20.5): on 1.20.1 a plain buffer (items carry no registry data yet) */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {
    public RegistryFriendlyByteBuf(ByteBuf source) {
        super(source);
    }

    /** As later versions make one: the registries are not needed on 1.20.1 */
    public RegistryFriendlyByteBuf(ByteBuf source, net.minecraft.core.RegistryAccess registries) {
        super(source);
    }
}
