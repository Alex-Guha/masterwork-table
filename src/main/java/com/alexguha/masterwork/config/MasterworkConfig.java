/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.config;

import java.util.List;
import java.util.Map;

/** The mod's settings (each loader keeps them in its own config file; on NeoForge, {@code masterwork-common.toml}) */
public interface MasterworkConfig {
    /** The vanilla recipes the table takes over (the same recipe, made at the table), each a switch of its own */
    List<String> CONVERSIONS = List.of("beacon", "conduit", "mace");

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

    /** How far around the table storage counts: 8 by default, 16 at most */
    int maxRadius();

    /**
     * Sets every value and saves the file, for our own config screen ({@code client.ConfigScreen}, on the loaders without
     * a config screen of their own); {@code conversions} by name, those missing kept
     */
    default void set(ExclusiveMode exclusiveMode, int maxRadius, Map<String, Boolean> conversions) {
        throw new UnsupportedOperationException("this loader's config is edited by its own screen");
    }
}
