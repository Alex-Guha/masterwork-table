/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.alexguha.masterwork.platform.Vanilla;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
//? if >=26.1 {
/*import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
*///?} else {
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * One thing a player must have done or be to craft a recipe, from its {@code "requirements"} list. Tested on the
 * server only: clients get the description and whether it is met, never the requirement itself.
 * <pre>
 * {"type": "advancement", "advancement": "minecraft:end/kill_dragon"}
 * {"type": "stat", "stat_type": "minecraft:custom", "stat": "minecraft:play_time", "min": 72000}
 * {"type": "dimension", "dimension": "minecraft:the_nether"}
 * {"type": "xp_level", "min": 30}
 * {"type": "predicate", "predicate": {an entity predicate, as in advancements}, "description": "Stand in the rain"}
 * </pre>
 */
public sealed interface Requirement {
    Codec<Requirement> CODEC = Codec.STRING.partialDispatch("type",
        requirement -> DataResult.success(requirement.type()), Requirement::codecOf);

    /** The {@code "type"} that names this kind of requirement in JSON */
    String type();

    boolean test(ServerPlayer player);

    /** A line for the menu and JEI; the server makes it, as only the server knows advancements' titles */
    Component describe(MinecraftServer server);

    private static DataResult<MapCodec<? extends Requirement>> codecOf(String type) {
        return switch (type) {
            case AdvancementDone.TYPE -> DataResult.success(AdvancementDone.CODEC);
            case StatAtLeast.TYPE -> DataResult.success(StatAtLeast.CODEC);
            case InDimension.TYPE -> DataResult.success(InDimension.CODEC);
            case XpLevelAtLeast.TYPE -> DataResult.success(XpLevelAtLeast.CODEC);
            case MatchesPredicate.TYPE -> DataResult.success(MatchesPredicate.CODEC);
            default -> DataResult.error(() -> "Unknown requirement type \"" + type
                + "\": use advancement, stat, dimension, xp_level or predicate");
        };
    }

    /** The player has completed an advancement */
    record AdvancementDone(ResourceLocation advancement) implements Requirement {
        static final String TYPE = "advancement";
        static final MapCodec<AdvancementDone> CODEC = ResourceLocation.CODEC.fieldOf("advancement")
            .xmap(AdvancementDone::new, AdvancementDone::advancement);

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(ServerPlayer player) {
            // advancements load after recipes, so a missing one is only found here: it is never met
            AdvancementHolder holder = Vanilla.server(player).getAdvancements().get(advancement);
            return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
        }

        @Override
        public Component describe(MinecraftServer server) {
            AdvancementHolder holder = server.getAdvancements().get(advancement);
            Component title = Optional.ofNullable(holder)
                .flatMap(found -> found.value().display())
                .map(DisplayInfo::getTitle)
                .orElse(Component.literal(advancement.toString()));
            return Component.translatable("masterwork.requirement.advancement", title);
        }
    }

    /** One of the player's statistics has reached a value: blocks mined, mobs killed, time played... */
    record StatAtLeast(Stat<?> stat, int min) implements Requirement {
        static final String TYPE = "stat";
        static final MapCodec<StatAtLeast> CODEC = BuiltInRegistries.STAT_TYPE.byNameCodec()
            .dispatchMap("stat_type", requirement -> requirement.stat().getType(), StatAtLeast::codecOf);

        /** The rest of the entry once its stat type is known: {@code "stat"} is an id from that type's registry */
        @SuppressWarnings("unchecked")
        private static <T> MapCodec<StatAtLeast> codecOf(StatType<T> statType) {
            return RecordCodecBuilder.mapCodec(instance -> instance.group(
                statType.getRegistry().byNameCodec().fieldOf("stat")
                    .forGetter(requirement -> (T) requirement.stat().getValue()),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min").forGetter(StatAtLeast::min)
            ).apply(instance, (value, min) -> new StatAtLeast(statType.get(value), min)));
        }

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(ServerPlayer player) {
            return player.getStats().getValue(stat) >= min;
        }

        @Override
        public Component describe(MinecraftServer server) {
            return Component.translatable("masterwork.requirement.stat", name(), stat.format(min));
        }

        /** As the statistics screen names it: "Times Mined (Stone)", "Zombie killed", "Time Played" */
        private Component name() {
            Object value = stat.getValue();
            if (value instanceof ResourceLocation custom) {
                return Component.translatable("stat." + custom.toLanguageKey());
            }
            Component of = switch (value) {
                case Block block -> block.getName();
                case Item item -> Component.translatable(item.getDescriptionId());
                case EntityType<?> entity -> entity.getDescription();
                default -> Component.literal(value.toString());
            };
            if (stat.getType() == Stats.ENTITY_KILLED) {
                return Component.translatable("masterwork.requirement.stat.killed", of);
            }
            if (stat.getType() == Stats.ENTITY_KILLED_BY) {
                return Component.translatable("masterwork.requirement.stat.killed_by", of);
            }
            return Component.translatable("masterwork.requirement.stat.of", stat.getType().getDisplayName(), of);
        }
    }

    /** The player is in a dimension */
    record InDimension(ResourceKey<Level> dimension) implements Requirement {
        static final String TYPE = "dimension";
        static final MapCodec<InDimension> CODEC = Level.RESOURCE_KEY_CODEC.fieldOf("dimension")
            .xmap(InDimension::new, InDimension::dimension);

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(ServerPlayer player) {
            return player.level().dimension() == dimension;
        }

        @Override
        public Component describe(MinecraftServer server) {
            // vanilla has no names for dimensions: our language file names its three, others show their id
            ResourceLocation id = Vanilla.location(dimension);
            Component name = Component.translatableWithFallback("dimension." + id.toLanguageKey(), id.toString());
            return Component.translatable("masterwork.requirement.dimension", name);
        }
    }

    /** The player's experience level is at least {@code min}; crafting doesn't spend it */
    record XpLevelAtLeast(int min) implements Requirement {
        static final String TYPE = "xp_level";
        static final MapCodec<XpLevelAtLeast> CODEC = ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min")
            .xmap(XpLevelAtLeast::new, XpLevelAtLeast::min);

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(ServerPlayer player) {
            return player.experienceLevel >= min;
        }

        @Override
        public Component describe(MinecraftServer server) {
            return Component.translatable("masterwork.requirement.xp_level", min);
        }
    }

    /**
     * Vanilla's entity predicate, for anything the other kinds can't say: the same format as an advancement trigger's
     * {@code "player"}, an object or a list of loot conditions (from 26.1 one loot condition, or a predicate file's id;
     * either form loads on every version: {@link Vanilla#PLAYER_PREDICATE}). Shown as its {@code "description"}, if it
     * has one.
     */
    //? if >=26.1 {
    /*record MatchesPredicate(Holder<LootItemCondition> predicate, Optional<Component> description) implements Requirement {
        static final String TYPE = "predicate";
        static final MapCodec<MatchesPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vanilla.PLAYER_PREDICATE.fieldOf("predicate").forGetter(MatchesPredicate::predicate),
    *///?} else {
    record MatchesPredicate(ContextAwarePredicate predicate, Optional<Component> description) implements Requirement {
        static final String TYPE = "predicate";
        static final MapCodec<MatchesPredicate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vanilla.PLAYER_PREDICATE.fieldOf("predicate").forGetter(MatchesPredicate::predicate),
    //?}
            ComponentSerialization.CODEC.optionalFieldOf("description").forGetter(MatchesPredicate::description)
        ).apply(instance, MatchesPredicate::new));

        @Override
        public String type() {
            return TYPE;
        }

        @Override
        public boolean test(ServerPlayer player) {
            //? if >=26.1 {
            /*return predicate.value().test(EntityPredicate.createContext(player, player));
            *///?} else {
            return predicate.matches(EntityPredicate.createContext(player, player));
            //?}
        }

        @Override
        public Component describe(MinecraftServer server) {
            return description.orElse(Component.translatable("masterwork.requirement.predicate"));
        }
    }
}
