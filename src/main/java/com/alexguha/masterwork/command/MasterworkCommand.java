/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.command;

import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.mojang.brigadier.CommandDispatcher;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * {@code /masterwork}, for operators: what the mod has loaded, for pack makers and tests.
 * <ul>
 * <li>{@code /masterwork recipes}: every Masterwork recipe, its ingredients and result; returns how many there are.</li>
 * </ul>
 */
public final class MasterworkCommand {
    private MasterworkCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("masterwork")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("recipes").executes(context -> listRecipes(context.getSource()))));
    }

    private static int listRecipes(CommandSourceStack source) {
        List<RecipeHolder<MasterworkRecipe>> recipes = source.getServer().getRecipeManager()
            .getAllRecipesFor(MasterworkRecipes.TYPE.get()).stream()
            .sorted(Comparator.comparing(holder -> holder.id().toString()))
            .toList();
        source.sendSuccess(() -> Component.literal(recipes.size() + " Masterwork recipes"), false);
        for (RecipeHolder<MasterworkRecipe> holder : recipes) {
            MasterworkRecipe recipe = holder.value();
            String ingredients = recipe.ingredients().stream()
                .map(MasterworkCommand::describe)
                .collect(Collectors.joining(", "));
            String result = recipe.result().getCount() + " × " + BuiltInRegistries.ITEM.getKey(recipe.result().getItem());
            source.sendSuccess(() -> Component.literal(holder.id() + ": " + result + " from " + ingredients), false);
        }
        return recipes.size();
    }

    private static String describe(CountedIngredient ingredient) {
        return String.format("%,d × %s", ingredient.count(), ingredient.ingredientJson());
    }
}
