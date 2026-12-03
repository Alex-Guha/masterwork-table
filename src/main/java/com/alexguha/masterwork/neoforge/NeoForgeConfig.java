/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.config.MasterworkConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@link MasterworkConfig} as NeoForge's COMMON config: read before recipes load, so the conversions' condition sees it */
final class NeoForgeConfig implements MasterworkConfig {
    static final NeoForgeConfig INSTANCE;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new NeoForgeConfig(builder);
        SPEC = builder.build();
    }

    private final ModConfigSpec.EnumValue<ExclusiveMode> exclusiveMode;
    private final Map<String, ModConfigSpec.BooleanValue> conversions = new LinkedHashMap<>();
    private final ModConfigSpec.IntValue maxRadius;

    private NeoForgeConfig(ModConfigSpec.Builder builder) {
        builder.push("recipes");
        exclusiveMode = builder
            .comment("Whether a Masterwork recipe removes every other recipe making its item, so that the table is the only",
                "way to make it: NEVER, PER_RECIPE (as each recipe's \"exclusive\" says, true unless set false) or ALWAYS.",
                "Applies at the next /reload or restart.")
            .defineEnum("exclusive_mode", ExclusiveMode.PER_RECIPE);
        builder.pop();
        builder.comment("Vanilla recipes the table takes over: the vanilla recipe is removed and a Masterwork one added.",
            "All off: the vanilla game is untouched. Applies at the next restart.").push("conversions");
        for (String name : CONVERSIONS) {
            conversions.put(name, builder.comment("The " + name + "'s recipe").define(name, false));
        }
        builder.pop();
        builder.push("storage");
        maxRadius = builder
            .comment("How far around the table storage counts, at most, in blocks (a cube; the table reaches 8)")
            .defineInRange("max_radius", 8, 1, 8);
        builder.pop();
    }

    @Override
    public ExclusiveMode exclusiveMode() {
        return exclusiveMode.get();
    }

    @Override
    public boolean conversion(String name) {
        ModConfigSpec.BooleanValue value = conversions.get(name);
        return value != null && value.get();
    }

    @Override
    public int maxRadius() {
        return maxRadius.get();
    }
}
