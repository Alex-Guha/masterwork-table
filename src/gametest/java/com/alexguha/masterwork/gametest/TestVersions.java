/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.Collection;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.nbt.ListTag;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
*///?}
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestHelper;
//? if >=1.21.11 {
/*import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
*///?}

/** The test helpers' calls whose shape changed between Minecraft versions, as {@code platform.Vanilla} for the mod */
public final class TestVersions {
    private TestVersions() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T blockEntity(GameTestHelper helper, BlockPos pos) {
        //? if >=1.21.11 {
        /*return (T) helper.getBlockEntity(pos, BlockEntity.class);
        *///?} else {
        return (T) helper.getBlockEntity(pos);
        //?}
    }

    /** Loads a block entity from its saved tag, as a chunk does */
    public static void load(BlockEntity entity, CompoundTag tag, HolderLookup.Provider registries) {
        //? if >=1.21.11 {
        /*entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        *///?} else if >=1.21 {
        entity.loadWithComponents(tag, registries);
        //?} else {
        /*entity.load(tag);
        *///?}
    }

    /** A tag's child tag (an empty one, not kept, if it has none) */
    public static CompoundTag child(CompoundTag tag, String key) {
        //? if >=1.21.11 {
        /*return tag.getCompoundOrEmpty(key);
        *///?} else {
        return tag.getCompound(key);
        //?}
    }

    /** A tag's string, empty if it has none */
    public static String string(CompoundTag tag, String key) {
        //? if >=1.21.11 {
        /*return tag.getStringOr(key, "");
        *///?} else {
        return tag.getString(key);
        //?}
    }

    public static void putUuid(CompoundTag tag, String key, UUID uuid) {
        //? if >=1.21.11 {
        /*tag.store(key, UUIDUtil.CODEC, uuid);
        *///?} else {
        tag.putUUID(key, uuid);
        //?}
    }

    /** Locks a container's saved tag to a key: an item named {@code name} */
    public static void lock(CompoundTag tag, String name) {
        //? if >=1.21.11 {
        /*CompoundTag components = new CompoundTag();
        components.putString("minecraft:custom_name", name);
        CompoundTag lock = new CompoundTag();
        lock.put("components", components);
        tag.put("lock", lock);
        *///?} else {
        tag.putString("Lock", name);
        //?}
    }

    public static void moveTo(Entity entity, Vec3 pos) {
        //? if >=1.21.11 {
        /*entity.snapTo(pos);
        *///?} else {
        entity.moveTo(pos);
        //?}
    }

    /** An ingredient of every item in a tag */
    public static Ingredient ingredient(TagKey<Item> tag) {
        //? if >=1.21.11 {
        /*return Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(tag));
        *///?} else {
        return Ingredient.of(tag);
        //?}
    }

    /** What the crafting table makes of this 3×3 grid, in reading order; empty when no recipe matches */
    public static ItemStack craftingResult(GameTestHelper helper, List<ItemStack> cells) {
        RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();
        //? if >=26.1 {
        /*CraftingInput grid = CraftingInput.of(3, 3, cells);
        return recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
            .map(recipe -> recipe.value().assemble(grid)).orElse(ItemStack.EMPTY);
        *///?} else if >=1.21 {
        CraftingInput grid = CraftingInput.of(3, 3, cells);
        return recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
            .map(recipe -> recipe.value().assemble(grid, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        //?} else {
        /*TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < cells.size(); i++) {
            grid.setItem(i, cells.get(i));
        }
        return recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
            .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        *///?}
    }

    /** Loads a crossbow with one item */
    public static void loadCrossbow(ItemStack crossbow, Item item) {
        //? if >=26.1 {
        /*crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new net.minecraft.world.item.ItemStackTemplate(item)));
        *///?} else if >=1.21 {
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(item)));
        //?} else {
        /*ListTag projectiles = new ListTag();
        projectiles.add(new ItemStack(item).save(new CompoundTag()));
        crossbow.getOrCreateTag().put("ChargedProjectiles", projectiles);
        crossbow.getOrCreateTag().putBoolean("Charged", true);
        *///?}
    }

    /** Names a stack, as an anvil does */
    public static void name(ItemStack stack, String name) {
        //? if >=1.21 {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        //?} else {
        /*stack.setHoverName(Component.literal(name));
        *///?}
    }

    /** Gives a stack data of another mod's (custom data; on 1.20.1 a key of its tag) */
    public static void customData(ItemStack stack, CompoundTag data) {
        //? if >=1.21 {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        //?} else {
        /*stack.getOrCreateTag().merge(data);
        *///?}
    }

    /** Gives a stack something of vanilla's that only names a kind or a look (an epic rarity; on 1.20.1 a model) */
    public static void giveKind(ItemStack stack) {
        //? if >=1.21 {
        stack.set(DataComponents.RARITY, Rarity.EPIC);
        //?} else {
        /*stack.getOrCreateTag().putInt("CustomModelData", 7);
        *///?}
    }

    /** Enchants a stack with one of vanilla's enchantments ({@code Enchantments.X}) */
    //? if >=1.21 {
    public static void enchant(ItemStack stack, GameTestHelper helper, ResourceKey<Enchantment> enchantment, int level) {
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
    }
    //?} else {
    /*public static void enchant(ItemStack stack, GameTestHelper helper, Enchantment enchantment, int level) {
        stack.enchant(enchantment, level);
    }
    *///?}

    /** How many enchantments a stack has */
    public static int enchantments(ItemStack stack) {
        //? if >=1.21 {
        return stack.getEnchantments().size();
        //?} else {
        /*return EnchantmentHelper.getEnchantments(stack).size();
        *///?}
    }

    /** A stack's data, for a test's message */
    public static Object data(ItemStack stack) {
        //? if >=1.21 {
        return stack.getComponentsPatch();
        //?} else {
        /*return stack.getTag();
        *///?}
    }

    /** A block entity's saved data, as a chunk saves it */
    public static CompoundTag save(BlockEntity entity, GameTestHelper helper) {
        //? if >=1.21 {
        return entity.saveWithoutMetadata(helper.getLevel().registryAccess());
        //?} else {
        /*return entity.saveWithoutMetadata();
        *///?}
    }

    /** What players around are sent of a block entity */
    public static CompoundTag updateTag(BlockEntity entity, GameTestHelper helper) {
        //? if >=1.21 {
        return entity.getUpdateTag(helper.getLevel().registryAccess());
        //?} else {
        /*return entity.getUpdateTag();
        *///?}
    }

    /** Whether a loot container's loot is still to be rolled */
    public static boolean lootToRoll(RandomizableContainerBlockEntity container) {
        //? if >=1.21 {
        return container.getLootTable() != null;
        //?} else {
        /*return ((com.alexguha.masterwork.mixin.RandomizableContainerAccessor) container).masterwork$lootTable() != null;
        *///?}
    }

    /** Gives a player an advancement, every criterion of it */
    public static void award(ServerPlayer player, MinecraftServer server, ResourceLocation id) {
        //? if >=1.21 {
        net.minecraft.advancements.AdvancementHolder advancement = server.getAdvancements().get(id);
        for (String criterion : advancement.value().criteria().keySet()) {
        //?} else {
        /*net.minecraft.advancements.Advancement advancement = server.getAdvancements().getAdvancement(id);
        for (String criterion : advancement.getCriteria().keySet()) {
        *///?}
            player.getAdvancements().award(advancement, criterion);
        }
    }

    /** Whether a player has an advancement */
    public static boolean done(ServerPlayer player, ResourceLocation id) {
        return com.alexguha.masterwork.platform.Vanilla.advancementDone(player, id);
    }

    /** Every recipe a manager holds, as holders */
    public static Collection<RecipeHolder<?>> recipes(RecipeManager manager) {
        //? if >=1.21 {
        return manager.getRecipes();
        //?} else {
        /*return manager.getRecipes().stream().<RecipeHolder<?>>map(RecipeHolder::of).toList();
        *///?}
    }

    /** The registries recipes are read with: from 26.1 recipes are a registry's, among the server's reloadable ones */
    public static HolderLookup.Provider recipeRegistries(GameTestHelper helper) {
        //? if >=26.1 {
        /*return helper.getLevel().getServer().reloadableRegistries().lookup();
        *///?} else {
        return helper.getLevel().registryAccess();
        //?}
    }

    /** JSON read as a datapack is, with the level's registries */
    public static com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> jsonOps(GameTestHelper helper) {
        //? if >=1.21 {
        return helper.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        //?} else {
        /*return net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, helper.getLevel().registryAccess());
        *///?}
    }

    /**
     * A mock player in the level ({@code GameTestHelper.makeMockServerPlayerInLevel}). On Forge 1.20.1 that one fails
     * as it joins (Forge puts its network filters into the connection's channel, which the mock has none of): there it
     * gets an embedded channel, as a real connection would have one
     */
    @SuppressWarnings("removal")
    public static ServerPlayer mockPlayer(GameTestHelper helper) {
        //? if forge {
        /*ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
            new com.mojang.authlib.GameProfile(UUID.randomUUID(), "test-mock-player")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return true;
            }
        };
        net.minecraft.network.Connection connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player);
        return player;
        *///?} else {
        return helper.makeMockServerPlayerInLevel();
        //?}
    }
}
