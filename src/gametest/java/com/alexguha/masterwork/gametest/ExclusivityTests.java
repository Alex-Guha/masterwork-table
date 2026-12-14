/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.config.MasterworkConfig.ExclusiveMode;
import com.alexguha.masterwork.recipe.Exclusivity;
import com.alexguha.masterwork.platform.Vanilla;
//? if >=1.21.11 {
/*import com.alexguha.masterwork.mixin.RecipeManagerAccessor;
import net.minecraft.world.item.crafting.RecipeMap;
*///?}
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.NonNullList;
//? if neoforge && >=1.21.11 {
/*import com.alexguha.masterwork.gametest.neoforge.GameTest;
*///?} else if fabric && >=1.21.11 {
/*import net.fabricmc.fabric.api.gametest.v1.GameTest;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
//?}
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
//? if neoforge && <1.21.11 {
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}

/**
 * Exclusivity: a Masterwork recipe removes the other recipes for its item. The test recipes are in
 * src/gametest/resources (the sword's, the cake's and the twins' are exclusive; bread_extra is not).
 */
//? if neoforge && <1.21.11 {
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
//?}
public final class ExclusivityTests {
    // public: Fabric's GameTest runner makes one
    public ExclusivityTests() {
    }

    private static boolean loaded(RecipeManager recipes, String id) {
        return Vanilla.recipe(recipes, ResourceLocation.parse(id)).isPresent();
    }

    @GameTest(template = Templates.EMPTY)
    public void perRecipe(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();
        helper.assertTrue(!loaded(recipes, "minecraft:diamond_sword") && !loaded(recipes, "minecraft:cake"),
            "vanilla's diamond sword and cake recipes removed: Masterwork recipes make them");
        helper.assertTrue(loaded(recipes, "masterwork_test:sword") && loaded(recipes, "masterwork_test:bucket"),
            "the Masterwork recipes themselves kept");
        helper.assertTrue(loaded(recipes, "minecraft:bread"), "bread_extra is not exclusive: vanilla's bread kept");
        helper.assertTrue(!loaded(recipes, "masterwork_test:book_sharpness") && loaded(recipes, "masterwork_test:book_efficiency"),
            "a Masterwork Sharpness book removes the other Sharpness book recipe, and no other enchanted book's");
        helper.assertTrue(Exclusivity.removed().contains(ResourceLocation.parse("minecraft:diamond_sword")),
            "listed for /masterwork exclusive");
        helper.assertTrue(!loaded(recipes, "minecraft:beacon") && loaded(recipes, "masterwork:beacon")
                && !loaded(recipes, "minecraft:conduit") && loaded(recipes, "masterwork:conduit")
                && !loaded(recipes, "minecraft:mace") && loaded(recipes, "masterwork:mace"),
            "the conversions on by default, and exclusive: our beacon, conduit and mace, not vanilla's");
        helper.succeed();
    }

    /** Mods that read recipes in their own reload listener, or when tags are bound, see them already removed */
    @GameTest(template = Templates.EMPTY)
    public void removedBeforeOtherModsLook(GameTestHelper helper) {
        helper.assertTrue(Boolean.FALSE.equals(RecipeWatchers.swordSeenByReloadListener),
            "another mod's reload listener saw no diamond sword recipe");
        helper.assertTrue(Boolean.FALSE.equals(RecipeWatchers.swordSeenWhenTagsUpdated),
            "the first tags-updated listener saw no diamond sword recipe");
        helper.succeed();
    }

    /** A recipe another mod hides from getRecipes() (stage mods do) survives the rebuild that removes the others */
    @GameTest(template = Templates.EMPTY)
    public void recipesOthersHideAreKept(GameTestHelper helper) {
        ResourceLocation hidden = ResourceLocation.withDefaultNamespace("bread");
        RecipeManager filtered = new RecipeManager(TestVersions.recipeRegistries(helper)) {
            @Override
            public Collection<RecipeHolder<?>> getRecipes() {
                return super.getRecipes().stream().filter(recipe -> !Vanilla.id(recipe).equals(hidden)).toList();
            }
        };
        //? if >=26.1 {
        /*// recipes are a registry's elements from 26.1: a manager made of them holds vanilla's sword recipe, which only the
        // server's manager lost
        ResourceLocation sword = ResourceLocation.withDefaultNamespace("diamond_sword");
        *///?} else if >=1.21.11 {
        /*List<RecipeHolder<?>> recipes = new ArrayList<>(helper.getLevel().getServer().getRecipeManager().getRecipes());
        ResourceLocation sword = ResourceLocation.fromNamespaceAndPath("masterwork_test", "another_sword");
        recipes.add(Vanilla.holder(sword, new ShapelessRecipe("", CraftingBookCategory.EQUIPMENT,
            new ItemStack(Items.DIAMOND_SWORD), List.of(Ingredient.of(Items.STICK)))));
        ((RecipeManagerAccessor) filtered).masterwork$setRecipes(RecipeMap.create(recipes));
        *///?} else {
        List<RecipeHolder<?>> recipes = new ArrayList<>(helper.getLevel().getServer().getRecipeManager().getRecipes());
        ResourceLocation sword = ResourceLocation.fromNamespaceAndPath("masterwork_test", "another_sword");
        recipes.add(new RecipeHolder<>(sword, new ShapelessRecipe("", CraftingBookCategory.EQUIPMENT,
            new ItemStack(Items.DIAMOND_SWORD), NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.STICK)))));
        filtered.replaceRecipes(recipes);
        //?}
        Exclusivity.removeFrom(filtered, TestVersions.recipeRegistries(helper), ExclusiveMode.PER_RECIPE);
        helper.assertTrue(Vanilla.recipe(filtered, sword).isEmpty(), "the other diamond sword recipe removed");
        helper.assertTrue(Vanilla.recipe(filtered, hidden).isPresent(), "the hidden bread recipe kept");
        helper.succeed();
    }

    @GameTest(template = Templates.EMPTY)
    public void modes(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();
        List<ResourceLocation> always = Exclusivity.toRemove(recipes.getRecipes(), helper.getLevel().registryAccess(),
            ExclusiveMode.ALWAYS).stream().map(Vanilla::id).toList();
        helper.assertTrue(always.contains(ResourceLocation.parse("minecraft:bread")),
            "exclusive_mode always: bread_extra, though not exclusive itself, overruled");
        helper.assertTrue(Exclusivity.toRemove(recipes.getRecipes(), helper.getLevel().registryAccess(), ExclusiveMode.NEVER)
            .isEmpty(), "exclusive_mode never: nothing removed");
        helper.succeed();
    }

    @GameTest(template = Templates.EMPTY)
    public void theTableIsCrafted(GameTestHelper helper) {
        ItemStack slab = new ItemStack(Items.SMOOTH_QUARTZ_SLAB);
        CraftingInput grid = CraftingInput.of(3, 3, List.of(
            slab, new ItemStack(Items.AMETHYST_SHARD), slab,
            ItemStack.EMPTY, new ItemStack(Items.QUARTZ_PILLAR), ItemStack.EMPTY,
            slab, new ItemStack(Items.OBSIDIAN), slab));
        ItemStack made = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
            .map(recipe -> TestVersions.assemble(recipe.value(), grid, helper)).orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(MasterworkBlocks.TABLE_ITEM.get()),
            "the crafting table makes the Masterwork Table: quartz slabs at the corners, an amethyst shard, a quartz pillar"
                + " and obsidian down the middle; got " + made);
        helper.succeed();
    }
}
