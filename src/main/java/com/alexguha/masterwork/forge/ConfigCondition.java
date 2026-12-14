/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.MasterworkConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/**
 * {@code {"type": "masterwork:config", "conversion": "beacon"}} in Forge's {@code "conditions"}: a load condition that
 * holds while that vanilla conversion is on in the config, for the conversions' own recipes
 */
record ConfigCondition(String conversion) implements ICondition {
    static final ResourceLocation ID = MasterworkTable.id("config");

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return ForgeConfig.INSTANCE.conversion(conversion);
    }

    static final class Serializer implements IConditionSerializer<ConfigCondition> {
        static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, ConfigCondition value) {
            json.addProperty("conversion", value.conversion());
        }

        @Override
        public ConfigCondition read(JsonObject json) {
            String name = GsonHelper.getAsString(json, "conversion");
            if (!MasterworkConfig.CONVERSIONS.contains(name)) {
                throw new JsonParseException("No conversion \"" + name + "\" in the config; there are " + MasterworkConfig.CONVERSIONS);
            }
            return new ConfigCondition(name);
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    }
}
