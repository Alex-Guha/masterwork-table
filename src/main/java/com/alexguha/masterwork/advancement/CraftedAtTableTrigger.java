/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
//? if >=26.1 {
/*import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
*///?} else {
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
//?}
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * {@code masterwork:crafted_at_table}: the player got the result of a craft at a Masterwork Table. Conditions, each
 * optional: {@code player}, {@code recipe} (the recipe's id) and {@code item} (an item predicate on the result).
 */
public class CraftedAtTableTrigger extends SimpleCriterionTrigger<CraftedAtTableTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, ResourceLocation recipe, ItemStack result) {
        trigger(player, instance -> instance.matches(recipe, result));
    }

    //? if >=26.1 {
    /*public record TriggerInstance(Optional<Holder<LootItemCondition>> player, Optional<ResourceLocation> recipe,
                                  Optional<ItemPredicate> item) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LootItemCondition.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
    *///?} else {
    public record TriggerInstance(Optional<ContextAwarePredicate> player, Optional<ResourceLocation> recipe,
                                  Optional<ItemPredicate> item) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
    //?}
            ResourceLocation.CODEC.optionalFieldOf("recipe").forGetter(TriggerInstance::recipe),
            ItemPredicate.CODEC.optionalFieldOf("item").forGetter(TriggerInstance::item)
        ).apply(instance, TriggerInstance::new));

        boolean matches(ResourceLocation craftedRecipe, ItemStack result) {
            return recipe.map(craftedRecipe::equals).orElse(true) && item.map(predicate -> predicate.test(result)).orElse(true);
        }
    }
}
