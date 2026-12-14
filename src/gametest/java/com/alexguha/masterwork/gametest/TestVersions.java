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
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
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
        *///?} else {
        entity.loadWithComponents(tag, registries);
        //?}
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

    /** What a crafting recipe makes of this grid */
    public static ItemStack assemble(Recipe<CraftingInput> recipe, CraftingInput grid, GameTestHelper helper) {
        //? if >=26.1 {
        /*return recipe.assemble(grid);
        *///?} else {
        return recipe.assemble(grid, helper.getLevel().registryAccess());
        //?}
    }

    /** A crossbow's load of one item */
    public static ChargedProjectiles chargedWith(Item item) {
        //? if >=26.1 {
        /*return ChargedProjectiles.of(new net.minecraft.world.item.ItemStackTemplate(item));
        *///?} else {
        return ChargedProjectiles.of(new ItemStack(item));
        //?}
    }

    /** The registries recipes are read with: from 26.1 recipes are a registry's, among the server's reloadable ones */
    public static HolderLookup.Provider recipeRegistries(GameTestHelper helper) {
        //? if >=26.1 {
        /*return helper.getLevel().getServer().reloadableRegistries().lookup();
        *///?} else {
        return helper.getLevel().registryAccess();
        //?}
    }
}
