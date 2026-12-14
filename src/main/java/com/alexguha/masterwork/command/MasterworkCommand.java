/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.command;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.Exclusivity;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.alexguha.masterwork.recipe.Requirement;
import com.alexguha.masterwork.platform.Vanilla;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
//? if >=26.4 {
/*import net.minecraft.commands.suggestions.SuggestionProviders;
*///?}
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * {@code /masterwork}, for operators: what the mod has loaded, for pack makers and tests.
 * <ul>
 * <li>{@code /masterwork recipes}: every Masterwork recipe, its ingredients, result and requirements; returns how many
 * there are.</li>
 * <li>{@code /masterwork requirements <recipe> [<player>]}: which of the recipe's requirements the player (by default
 * the one running it) meets; returns 1 if they meet them all, 0 if not.</li>
 * </ul>
 */
public final class MasterworkCommand {
    private static final DynamicCommandExceptionType NOT_A_RECIPE = new DynamicCommandExceptionType(
        id -> Component.literal("No Masterwork recipe " + id));

    private MasterworkCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("masterwork")
            //? if >=1.21.11 {
            /*.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            *///?} else {
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            //?}
            .then(Commands.literal("recipes").executes(context -> listRecipes(context.getSource())))
            .then(Commands.literal("exclusive").executes(context -> listExclusive(context.getSource())))
            .then(Commands.literal("requirements")
                .then(Commands.argument("recipe", ResourceLocationArgument.id())
                    //? if >=26.4 {
                    /*// a suggestion provider is a kind vanilla knows from 26.4: this one answers on the server
                    .suggests(SuggestionProviders.serverOnly((server, context, builder) -> SharedSuggestionProvider.suggestResource(
                        recipes(server).stream().map(Vanilla::id), builder)))
                    *///?} else {
                    .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                        recipes(context.getSource().getServer()).stream().map(Vanilla::id), builder))
                    //?}
                    .executes(context -> checkRequirements(context.getSource(),
                        ResourceLocationArgument.getId(context, "recipe"), context.getSource().getPlayerOrException()))
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> checkRequirements(context.getSource(),
                            ResourceLocationArgument.getId(context, "recipe"),
                            EntityArgument.getPlayer(context, "player")))))));
    }

    private static List<RecipeHolder<MasterworkRecipe>> recipes(MinecraftServer server) {
        return Vanilla.masterworkRecipes(server).stream()
            .sorted(Comparator.comparing(holder -> Vanilla.id(holder).toString()))
            .toList();
    }

    private static int listRecipes(CommandSourceStack source) {
        List<RecipeHolder<MasterworkRecipe>> recipes = recipes(source.getServer());
        source.sendSuccess(() -> Component.literal(recipes.size() + " Masterwork recipes"), false);
        for (RecipeHolder<MasterworkRecipe> holder : recipes) {
            MasterworkRecipe recipe = holder.value();
            String ingredients = recipe.ingredients().stream()
                .map(MasterworkCommand::describe)
                .collect(Collectors.joining(", "));
            ItemStack made = recipe.resultStack();
            String result = made.getCount() + " × " + BuiltInRegistries.ITEM.getKey(made.getItem());
            // the layout, when it leaves cells empty
            boolean packed = recipe.cells().equals(IntStream.range(0, recipe.cells().size()).boxed().toList());
            String layout = (packed ? "" : " in cells " + recipe.cells())
                + (recipe.xpCost() > 0 ? ", costs " + recipe.xpCost() + " levels" : "");
            source.sendSuccess(() -> Component.literal(Vanilla.id(holder) + ": " + result + " from " + ingredients + layout), false);
            for (Component line : recipe.describeRequirements(source.getServer())) {
                source.sendSuccess(() -> Component.literal("  requires ").append(line), false);
            }
        }
        return recipes.size();
    }

    /** The recipes the last load removed because a Masterwork recipe makes their item */
    private static int listExclusive(CommandSourceStack source) {
        List<ResourceLocation> removed = Exclusivity.removed();
        String mode = MasterworkTable.platform().config().exclusiveMode().name().toLowerCase(Locale.ROOT);
        source.sendSuccess(() -> Component.literal(removed.size()
            + " recipes removed: Masterwork recipes make their items (exclusive_mode " + mode + ")"), false);
        for (ResourceLocation id : removed) {
            source.sendSuccess(() -> Component.literal("  " + id), false);
        }
        return removed.size();
    }

    private static String describe(CountedIngredient ingredient) {
        return String.format("%,d × %s", ingredient.count(), ingredient.ingredientJson());
    }

    private static int checkRequirements(CommandSourceStack source, ResourceLocation id, ServerPlayer player)
            throws CommandSyntaxException {
        RecipeHolder<MasterworkRecipe> holder = recipes(source.getServer()).stream()
            .filter(recipe -> Vanilla.id(recipe).equals(id))
            .findFirst()
            .orElseThrow(() -> NOT_A_RECIPE.create(id));
        MasterworkRecipe recipe = holder.value();
        for (Requirement requirement : recipe.requirements()) {
            boolean met = requirement.test(player);
            Component line = Component.literal(met ? "  met: " : "  not met: ")
                .withStyle(met ? ChatFormatting.GREEN : ChatFormatting.RED)
                .append(requirement.describe(source.getServer()));
            source.sendSuccess(() -> line, false);
        }
        boolean allMet = recipe.requirementsMet(player);
        source.sendSuccess(() -> Component.literal(player.getScoreboardName()
            + (allMet ? " may craft " : " may not craft yet ") + id), false);
        return allMet ? 1 : 0;
    }
}
