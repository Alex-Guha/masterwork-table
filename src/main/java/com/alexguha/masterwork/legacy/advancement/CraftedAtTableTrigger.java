/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.advancement;

import com.alexguha.masterwork.MasterworkTable;
import com.google.gson.JsonObject;
import java.util.Optional;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

/**
 * {@code masterwork:crafted_at_table} on 1.20.1, where a trigger names itself and reads its JSON by hand (later
 * versions: {@code advancement/CraftedAtTableTrigger.java}). Conditions, each optional: {@code player}, {@code recipe}
 * (the recipe's id) and {@code item} (an item predicate on the result).
 */
public class CraftedAtTableTrigger extends SimpleCriterionTrigger<CraftedAtTableTrigger.TriggerInstance> {
    static final ResourceLocation ID = MasterworkTable.id("crafted_at_table");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        Optional<ResourceLocation> recipe = json.has("recipe")
            ? Optional.of(new ResourceLocation(GsonHelper.getAsString(json, "recipe"))) : Optional.empty();
        return new TriggerInstance(player, recipe, ItemPredicate.fromJson(json.get("item")));
    }

    public void trigger(ServerPlayer player, ResourceLocation recipe, ItemStack result) {
        trigger(player, instance -> instance.matches(recipe, result));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final Optional<ResourceLocation> recipe;
        private final ItemPredicate item;

        public TriggerInstance(ContextAwarePredicate player, Optional<ResourceLocation> recipe, ItemPredicate item) {
            super(ID, player);
            this.recipe = recipe;
            this.item = item;
        }

        boolean matches(ResourceLocation craftedRecipe, ItemStack result) {
            return recipe.map(craftedRecipe::equals).orElse(true) && item.matches(result);
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            recipe.ifPresent(id -> json.addProperty("recipe", id.toString()));
            json.add("item", item.serializeToJson());
            return json;
        }
    }
}
