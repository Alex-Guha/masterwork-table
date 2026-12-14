/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.platform;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Optional;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
//? if >=1.21.11 {
/*import com.alexguha.masterwork.mixin.RecipeManagerAccessor;
import java.util.Set;
*///?}
//? if >=26.1 {
/*import net.minecraft.core.Holder;
import net.minecraft.util.Prediction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
*///?} else {
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
//?}
//? if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
*///?}

/**
 * Vanilla calls whose shape changed between the Minecraft versions we build for, each behind one method: the one
 * place their Stonecutter conditions live, so the rest of the code reads the same on every node. Recipe ids stay
 * {@link ResourceLocation}s in our code (on 1.21.2 and later a recipe's id is a {@code ResourceKey}).
 */
public final class Vanilla {
    /** An ingredient that lists at least one item, as this version writes it: the only ingredient codec from 1.21.2 */
    //? if >=1.21.11 {
    /*private static final Codec<Ingredient> NATIVE_INGREDIENT = Ingredient.CODEC;
    *///?} else {
    private static final Codec<Ingredient> NATIVE_INGREDIENT = Ingredient.CODEC_NONEMPTY;
    //?}

    /**
     * An ingredient that lists at least one item, read in either form vanilla has written: {@code {"item": "a:b"}} and
     * {@code {"tag": "a:b"}} (and lists of them) before 1.21.2, {@code "a:b"} and {@code "#a:b"} (and lists of them) from
     * then on, so a Masterwork recipe loads on every version whichever it was written for. The other form is turned into
     * this version's before vanilla's codec reads it; written in this version's. Loaders' custom ingredients pass as
     * they are.
     */
    public static final Codec<Ingredient> NON_EMPTY_INGREDIENT = Codec.of(NATIVE_INGREDIENT, new Decoder<>() {
        @Override
        public <T> DataResult<Pair<Ingredient, T>> decode(DynamicOps<T> ops, T input) {
            return NATIVE_INGREDIENT.decode(ops, ingredientForThisVersion(ops, input));
        }
    });

    private static <T> T ingredientForThisVersion(DynamicOps<T> ops, T input) {
        Optional<MapLike<T>> map = ops.getMap(input).result();
        if (map.isEmpty()) {
            Optional<java.util.stream.Stream<T>> list = ops.getStream(input).result();
            if (list.isPresent()) {
                return ops.createList(list.get().map(element -> ingredientForThisVersion(ops, element)));
            }
        }
        //? if >=1.21.11 {
        /*// {"item": "a:b"} is "a:b", {"tag": "a:b"} is "#a:b"
        if (map.isPresent() && map.get().entries().count() == 1) {
            T item = map.get().get("item");
            if (item != null) {
                return item;
            }
            T tag = map.get().get("tag");
            Optional<String> tagName = tag == null ? Optional.empty() : ops.getStringValue(tag).result();
            if (tagName.isPresent()) {
                return ops.createString("#" + tagName.get());
            }
        }
        *///?} else {
        // "a:b" is {"item": "a:b"}, "#a:b" is {"tag": "a:b"}
        Optional<String> name = ops.getStringValue(input).result();
        if (name.isPresent()) {
            return name.get().startsWith("#")
                ? ops.createMap(java.util.Map.of(ops.createString("tag"), ops.createString(name.get().substring(1))))
                : ops.createMap(java.util.Map.of(ops.createString("item"), input));
        }
        //?}
        return input;
    }

    /**
     * A predicate on the player (the {@code predicate} requirement), read in either form vanilla has written: before
     * 26.1 an entity predicate's object, or a list of loot conditions keyed {@code "condition"}; from 26.1 one loot
     * condition keyed {@code "type"}, or a predicate file's id. The other form is turned into this version's before
     * vanilla's codec reads it, so a Masterwork recipe loads on every version whichever it was written for; written in
     * this version's.
     */
    //? if >=26.1 {
    /*public static final Codec<Holder<LootItemCondition>> PLAYER_PREDICATE = Codec.of(LootItemCondition.CODEC, new Decoder<>() {
        @Override
        public <T> DataResult<Pair<Holder<LootItemCondition>, T>> decode(DynamicOps<T> ops, T input) {
            return LootItemCondition.CODEC.decode(ops, predicateForThisVersion(ops, input));
        }
    });
    private static final String CONDITION_TYPE = "type";
    private static final String OTHER_CONDITION_TYPE = "condition";
    *///?} else {
    public static final Codec<ContextAwarePredicate> PLAYER_PREDICATE = Codec.of(EntityPredicate.ADVANCEMENT_CODEC, new Decoder<>() {
        @Override
        public <T> DataResult<Pair<ContextAwarePredicate, T>> decode(DynamicOps<T> ops, T input) {
            return EntityPredicate.ADVANCEMENT_CODEC.decode(ops, predicateForThisVersion(ops, input));
        }
    });
    private static final String CONDITION_TYPE = "condition";
    private static final String OTHER_CONDITION_TYPE = "type";
    //?}

    private static <T> T predicateForThisVersion(DynamicOps<T> ops, T input) {
        Optional<MapLike<T>> map = ops.getMap(input).result();
        Optional<Stream<T>> list = map.isPresent() ? Optional.empty() : ops.getStream(input).result();
        //? if >=26.1 {
        /*// a list of conditions is all of them; an object that is no condition is an entity predicate on the player
        if (list.isPresent()) {
            return ops.createMap(Map.of(ops.createString("type"), ops.createString("minecraft:all_of"),
                ops.createString("terms"), ops.createList(list.get().map(term -> conditionForThisVersion(ops, term)))));
        }
        if (map.isPresent() && !isCondition(ops, map.get())) {
            return ops.createMap(Map.of(ops.createString("type"), ops.createString("minecraft:entity_properties"),
                ops.createString("entity"), ops.createString("this"), ops.createString("predicate"), input));
        }
        *///?} else {
        // one condition is a list of it
        if (map.isPresent() && isCondition(ops, map.get())) {
            return ops.createList(Stream.of(conditionForThisVersion(ops, input)));
        }
        //?}
        return conditionForThisVersion(ops, input);
    }

    /** Whether an object is a loot condition, in either form: what it names as its type is a loot condition type */
    private static <T> boolean isCondition(DynamicOps<T> ops, MapLike<T> map) {
        for (String key : List.of(CONDITION_TYPE, OTHER_CONDITION_TYPE)) {
            T type = map.get(key);
            ResourceLocation id = type == null ? null
                : ops.getStringValue(type).result().map(ResourceLocation::tryParse).orElse(null);
            if (id != null && BuiltInRegistries.LOOT_CONDITION_TYPE.containsKey(id)) {
                return true;
            }
        }
        return false;
    }

    /** The loot conditions in {@code input}, at any depth, with their type under this version's key */
    private static <T> T conditionForThisVersion(DynamicOps<T> ops, T input) {
        Optional<MapLike<T>> map = ops.getMap(input).result();
        if (map.isEmpty()) {
            Optional<Stream<T>> list = ops.getStream(input).result();
            return list.isPresent() ? ops.createList(list.get().map(element -> conditionForThisVersion(ops, element))) : input;
        }
        boolean condition = isCondition(ops, map.get()) && map.get().get(CONDITION_TYPE) == null;
        Map<T, T> converted = new LinkedHashMap<>();
        map.get().entries().forEach(entry -> {
            boolean typeKey = condition && ops.getStringValue(entry.getFirst()).result().orElse("").equals(OTHER_CONDITION_TYPE);
            converted.put(typeKey ? ops.createString(CONDITION_TYPE) : entry.getFirst(),
                conditionForThisVersion(ops, entry.getSecond()));
        });
        return ops.createMap(converted);
    }

    private Vanilla() {
    }

    /** The player's server */
    public static MinecraftServer server(ServerPlayer player) {
        //? if >=1.21.11 {
        /*return player.level().getServer();
        *///?} else {
        return player.server;
        //?}
    }

    /** The level the player is in */
    public static ServerLevel level(ServerPlayer player) {
        //? if >=1.21.11 {
        /*return player.level();
        *///?} else {
        return player.serverLevel();
        //?}
    }

    /** The player's main inventory and hotbar, the stacks themselves: no armor, no offhand */
    public static List<ItemStack> mainItems(Inventory inventory) {
        //? if >=1.21.11 {
        /*return inventory.getNonEquipmentItems();
        *///?} else {
        return inventory.items;
        //?}
    }

    /** A recipe's id */
    public static ResourceLocation id(RecipeHolder<?> recipe) {
        //? if >=1.21.11 {
        /*return recipe.id().identifier();
        *///?} else {
        return recipe.id();
        //?}
    }

    /** A recipe under this id, as the recipe manager would hold it */
    public static <R extends net.minecraft.world.item.crafting.Recipe<?>> RecipeHolder<R> holder(ResourceLocation id, R recipe) {
        //? if >=1.21.11 {
        /*return new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id), recipe);
        *///?} else {
        return new RecipeHolder<>(id, recipe);
        //?}
    }

    /** The recipe with this id, of any type */
    public static Optional<RecipeHolder<?>> recipe(RecipeManager recipes, ResourceLocation id) {
        //? if >=1.21.11 {
        /*return recipes.byKey(ResourceKey.create(Registries.RECIPE, id));
        *///?} else if >=1.21 {
        return recipes.byKey(id);
        //?} else {
        /*return recipes.byKey(id).map(RecipeHolder::of);
        *///?}
    }

    /** Every Masterwork recipe the manager holds */
    public static Collection<RecipeHolder<MasterworkRecipe>> masterworkRecipes(RecipeManager recipes) {
        //? if >=1.21.11 {
        /*return ((RecipeManagerAccessor) recipes).masterwork$recipes().byType(MasterworkRecipes.TYPE.get());
        *///?} else if >=1.21 {
        return recipes.getAllRecipesFor(MasterworkRecipes.TYPE.get());
        //?} else {
        /*return recipes.getAllRecipesFor(MasterworkRecipes.TYPE.get()).stream().map(RecipeHolder::of).toList();
        *///?}
    }

    /** Every Masterwork recipe on the server */
    public static Collection<RecipeHolder<MasterworkRecipe>> masterworkRecipes(MinecraftServer server) {
        return masterworkRecipes(server.getRecipeManager());
    }

    /** The items an ingredient lists, one stack of each (plain items: no components) */
    public static List<ItemStack> items(Ingredient ingredient) {
        //? if >=1.21.11 {
        /*return ingredient.items().map(item -> new ItemStack(item)).toList();
        *///?} else {
        return Arrays.asList(ingredient.getItems());
        //?}
    }

    /** The id a resource key names */
    public static ResourceLocation location(ResourceKey<?> key) {
        //? if >=1.21.11 {
        /*return key.identifier();
        *///?} else {
        return key.location();
        //?}
    }

    /** What a crafting grid's result slot tells vanilla when a player takes the result: the stat, the item's hook */
    public static void craftedBy(ItemStack result, ServerPlayer player) {
        //? if >=1.21.11 {
        /*result.onCraftedBy(player, result.getCount());
        *///?} else {
        result.onCraftedBy(player.level(), player, result.getCount());
        //?}
    }

    /** The recipe_crafted advancement trigger, for a recipe by its id */
    public static void triggerRecipeCrafted(ServerPlayer player, ResourceLocation recipe, List<ItemStack> ingredients) {
        //? if >=1.21.11 {
        /*CriteriaTriggers.RECIPE_CRAFTED.trigger(player, ResourceKey.create(Registries.RECIPE, recipe), ingredients);
        *///?} else {
        CriteriaTriggers.RECIPE_CRAFTED.trigger(player, recipe, ingredients);
        //?}
    }

    /** Drops a stack at the player's feet, as a crafting grid does with what a full inventory can't take */
    public static void drop(ServerPlayer player, ItemStack stack) {
        //? if >=26.1 {
        /*player.drop(stack, false, Prediction.SERVER_ONLY);
        *///?} else {
        player.drop(stack, false);
        //?}
    }

    /** A message over the player's hotbar */
    public static void actionBar(Player player, Component message) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(message);
        *///?} else {
        player.displayClientMessage(message, true);
        //?}
    }

    /** Whether the player has done the advancement; one that doesn't exist is never done */
    public static boolean advancementDone(ServerPlayer player, ResourceLocation id) {
        //? if <1.21 {
        /*net.minecraft.advancements.Advancement advancement = server(player).getAdvancements().getAdvancement(id);
        *///?} else {
        net.minecraft.advancements.AdvancementHolder advancement = server(player).getAdvancements().get(id);
        //?}
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    /** An advancement's title, if it exists and has one */
    public static Optional<Component> advancementTitle(MinecraftServer server, ResourceLocation id) {
        //? if <1.21 {
        /*return Optional.ofNullable(server.getAdvancements().getAdvancement(id))
            .map(net.minecraft.advancements.Advancement::getDisplay)
        *///?} else {
        return Optional.ofNullable(server.getAdvancements().get(id))
            .flatMap(found -> found.value().display())
        //?}
            .map(net.minecraft.advancements.DisplayInfo::getTitle);
    }

    /** A block click that did something, and swings the arm */
    public static InteractionResult used(Level level) {
        //? if >=1.21.11 {
        /*return InteractionResult.SUCCESS;
        *///?} else {
        return InteractionResult.sidedSuccess(level.isClientSide());
        //?}
    }

    /** A block's properties; on 1.21.2 and later they carry the block's id */
    public static BlockBehaviour.Properties blockProperties(String name) {
        //? if >=1.21.11 {
        /*return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, MasterworkTable.id(name)));
        *///?} else {
        return BlockBehaviour.Properties.of();
        //?}
    }

    /** The properties of a block's item, named as the block is ({@code block.<mod>.<name>}) */
    public static Item.Properties blockItemProperties(String name) {
        //? if >=1.21.11 {
        /*return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, MasterworkTable.id(name))).useBlockDescriptionPrefix();
        *///?} else {
        return new Item.Properties();
        //?}
    }

    /** A block entity type for one block (vanilla's factory type is private on Fabric from 1.21.2) */
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory,
                                                                             Block block) {
        //? if fabric && >=1.21.11 {
        /*return FabricBlockEntityTypeBuilder.<T>create(factory::apply, block).build();
        *///?} else if >=1.21.11 {
        /*return new BlockEntityType<>(factory::apply, Set.of(block));
        *///?} else {
        return BlockEntityType.Builder.of(factory::apply, block).build(null);
        //?}
    }
}
