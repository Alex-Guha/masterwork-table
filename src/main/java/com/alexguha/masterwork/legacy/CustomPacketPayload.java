/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import net.minecraft.resources.ResourceLocation;

/** Vanilla's {@code CustomPacketPayload} (1.20.5): a packet of ours, named by its type; sent through the platform */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
