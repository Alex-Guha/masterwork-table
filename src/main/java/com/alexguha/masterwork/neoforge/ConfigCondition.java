/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.config.MasterworkConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * {@code {"type": "masterwork:config", "conversion": "beacon"}}: a load condition that holds while that vanilla
 * conversion is on in the config, for the conversions' own recipes (and packs that want to follow them)
 */
record ConfigCondition(String conversion) implements ICondition {
    static final MapCodec<ConfigCondition> CODEC = Codec.STRING
        .validate(name -> MasterworkConfig.CONVERSIONS.contains(name) ? DataResult.success(name)
            : DataResult.error(() -> "No conversion \"" + name + "\" in the config; there are " + MasterworkConfig.CONVERSIONS))
        .fieldOf("conversion").xmap(ConfigCondition::new, ConfigCondition::conversion);

    @Override
    public boolean test(IContext context) {
        return NeoForgeConfig.INSTANCE.conversion(conversion);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
