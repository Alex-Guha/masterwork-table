/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge;

import com.alexguha.masterwork.config.MasterworkConfig;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * {@link MasterworkConfig} as Forge's COMMON config ({@code config/masterwork-common.toml}, as on every loader): read
 * before recipes load, so the conversions' condition sees it
 */
public final class ForgeConfig implements MasterworkConfig {
    static final ForgeConfig INSTANCE;
    static final ForgeConfigSpec SPEC;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        INSTANCE = new ForgeConfig(builder);
        SPEC = builder.build();
    }

    private final ForgeConfigSpec.EnumValue<ExclusiveMode> exclusiveMode;
    private final Map<String, ForgeConfigSpec.BooleanValue> conversions = new LinkedHashMap<>();
    private final ForgeConfigSpec.IntValue maxRadius;

    private ForgeConfig(ForgeConfigSpec.Builder builder) {
        exclusiveMode = builder
            .comment("Whether a Masterwork recipe removes every other recipe making its item, so that the table is the only",
                "way to make it: NEVER, PER_RECIPE (as each recipe's \"exclusive\" says, true unless set false) or ALWAYS.",
                "Applies at the next /reload or world load.")
            .defineEnum("exclusive_mode", ExclusiveMode.PER_RECIPE);
        maxRadius = builder
            .comment("How far around the table storage counts, in blocks (a cube): 8 by default, up to 16")
            .defineInRange("max_radius", 8, 1, 16);
        builder.comment("Vanilla recipes the table takes over: the vanilla recipe is removed and the same recipe added to",
            "the table. Applies at the next /reload or world load.").push("conversions");
        for (String name : CONVERSIONS) {
            conversions.put(name, builder.comment("The " + name + "'s recipe").define(name, true));
        }
        builder.pop();
    }

    @Override
    public ExclusiveMode exclusiveMode() {
        return exclusiveMode.get();
    }

    @Override
    public boolean conversion(String name) {
        ForgeConfigSpec.BooleanValue value = conversions.get(name);
        return value != null && value.get();
    }

    @Override
    public int maxRadius() {
        return maxRadius.get();
    }

    @Override
    public void set(ExclusiveMode exclusiveMode, int maxRadius, Map<String, Boolean> conversions) {
        this.exclusiveMode.set(exclusiveMode);
        this.maxRadius.set(Math.max(1, Math.min(16, maxRadius)));
        conversions.forEach((name, on) -> {
            ForgeConfigSpec.BooleanValue value = this.conversions.get(name);
            if (value != null) {
                value.set(on);
            }
        });
        SPEC.save();
    }
}
