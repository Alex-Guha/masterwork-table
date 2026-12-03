/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.config;

import java.util.List;

/** The mod's settings (each loader keeps them in its own config file; on NeoForge, {@code masterwork-common.toml}) */
public interface MasterworkConfig {
    /** The vanilla recipes the table can take over, each a switch of its own: off, the vanilla game is untouched */
    List<String> CONVERSIONS = List.of("beacon", "conduit");

    /** Whether a Masterwork recipe removes the other recipes for its item */
    enum ExclusiveMode {
        /** Never: Masterwork recipes are extra routes */
        NEVER,
        /** As each recipe says ({@code exclusive}, true unless set false) */
        PER_RECIPE,
        /** Always, whatever the recipe says */
        ALWAYS
    }

    ExclusiveMode exclusiveMode();

    /** Whether the conversion {@code name} (one of {@link #CONVERSIONS}) is on */
    boolean conversion(String name);

    /** How far around the table storage counts, at most; the table's own reach is 8 */
    int maxRadius();
}
