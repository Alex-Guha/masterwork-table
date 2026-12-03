/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.MasterworkConfig.ExclusiveMode;
import com.alexguha.masterwork.recipe.Exclusivity;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Exclusivity: a Masterwork recipe removes the other recipes for its item. The test recipes are in
 * src/gametest/resources (the sword's, the cake's and the twins' are exclusive; bread_extra is not).
 */
@GameTestHolder(MasterworkTable.MODID)
@PrefixGameTestTemplate(false)
public final class ExclusivityTests {
    private ExclusivityTests() {
    }

    private static boolean loaded(RecipeManager recipes, String id) {
        return recipes.byKey(ResourceLocation.parse(id)).isPresent();
    }

    @GameTest(template = "empty")
    public static void perRecipe(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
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

    @GameTest(template = "empty")
    public static void modes(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        List<ResourceLocation> always = Exclusivity.toRemove(recipes.getRecipes(), helper.getLevel().registryAccess(),
            ExclusiveMode.ALWAYS).stream().map(RecipeHolder::id).toList();
        helper.assertTrue(always.contains(ResourceLocation.parse("minecraft:bread")),
            "exclusive_mode always: bread_extra, though not exclusive itself, overruled");
        helper.assertTrue(Exclusivity.toRemove(recipes.getRecipes(), helper.getLevel().registryAccess(), ExclusiveMode.NEVER)
            .isEmpty(), "exclusive_mode never: nothing removed");
        helper.succeed();
    }
}
