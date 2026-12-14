/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.MasterworkConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.core.HolderLookup;
//? if >=1.21.11 {
/*import net.minecraft.resources.RegistryOps;
*///?}
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * {@code "fabric:load_conditions": [{"condition": "masterwork:config", "conversion": "beacon"}]}: Fabric's form of the
 * load condition that holds while that vanilla conversion is on in the config
 */
record ConfigCondition(String conversion) implements ResourceCondition {
    static final MapCodec<ConfigCondition> CODEC = Codec.STRING
        .validate(name -> MasterworkConfig.CONVERSIONS.contains(name) ? DataResult.success(name)
            : DataResult.error(() -> "No conversion \"" + name + "\" in the config; there are " + MasterworkConfig.CONVERSIONS))
        .fieldOf("conversion").xmap(ConfigCondition::new, ConfigCondition::conversion);
    static final ResourceConditionType<ConfigCondition> TYPE =
        ResourceConditionType.create(Ids.of(MasterworkTable.MODID, "config"), CODEC);

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    //? if >=26.4 {
    /*public boolean test(@Nullable net.minecraft.core.HolderGetter.Provider registryLookup) {
    *///?} else if >=1.21.11 {
    /*public boolean test(@Nullable RegistryOps.RegistryInfoLookup registryLookup) {
    *///?} else {
    public boolean test(@Nullable HolderLookup.Provider registryLookup) {
    //?}
        return MasterworkTable.platform().config().conversion(conversion);
    }
}
