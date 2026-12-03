/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.config.MasterworkConfig;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

/**
 * {@link MasterworkConfig} as NeoForge's COMMON config: read before recipes load, so the conversions' condition sees it.
 * No value is marked for a world restart: NeoForge refreshes those only when a world loads, and ours apply at the next
 * {@code /reload} too. The config screen marks the ones that wait for a reload ({@link #ON_RELOAD}) itself.
 */
public final class NeoForgeConfig implements MasterworkConfig {
    static final NeoForgeConfig INSTANCE;
    static final ModConfigSpec SPEC;

    /** The values recipes read when they load: a change waits for the next {@code /reload} or world load */
    public static final Set<String> ON_RELOAD;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        INSTANCE = new NeoForgeConfig(builder);
        SPEC = builder.build();
        Set<String> onReload = new LinkedHashSet<>();
        onReload.add("exclusive_mode");
        onReload.addAll(CONVERSIONS);
        ON_RELOAD = Set.copyOf(onReload);
    }

    /** {@link ExclusiveMode} with names the config screen can translate */
    public enum Exclusive implements TranslatableEnum {
        NEVER, PER_RECIPE, ALWAYS;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("masterwork.configuration.exclusive_mode." + name().toLowerCase(Locale.ROOT));
        }
    }

    private final ModConfigSpec.EnumValue<Exclusive> exclusiveMode;
    private final Map<String, ModConfigSpec.BooleanValue> conversions = new LinkedHashMap<>();
    private final ModConfigSpec.IntValue maxRadius;

    private NeoForgeConfig(ModConfigSpec.Builder builder) {
        exclusiveMode = builder
            .comment("Whether a Masterwork recipe removes every other recipe making its item, so that the table is the only",
                "way to make it: NEVER, PER_RECIPE (as each recipe's \"exclusive\" says, true unless set false) or ALWAYS.",
                "Applies at the next /reload or world load.")
            .defineEnum("exclusive_mode", Exclusive.PER_RECIPE);
        maxRadius = builder
            .comment("How far around the table storage counts, at most, in blocks (a cube; the table reaches 16)")
            .defineInRange("max_radius", 16, 1, 16);
        builder.comment("Vanilla recipes the table takes over: the vanilla recipe is removed and the same recipe added to",
            "the table. Applies at the next /reload or world load.").push("conversions");
        for (String name : CONVERSIONS) {
            conversions.put(name, builder.comment("The " + name + "'s recipe").define(name, true));
        }
        builder.pop();
    }

    @Override
    public ExclusiveMode exclusiveMode() {
        return ExclusiveMode.valueOf(exclusiveMode.get().name());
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

    /** What the reload-applied values are now, to tell whether the config screen changed any */
    public static Map<String, Object> onReloadValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("exclusive_mode", INSTANCE.exclusiveMode.get());
        INSTANCE.conversions.forEach((name, value) -> values.put(name, value.get()));
        return values;
    }
}
