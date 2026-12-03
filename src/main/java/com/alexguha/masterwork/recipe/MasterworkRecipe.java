/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A recipe the Masterwork Table crafts: up to nine counted ingredients, drawn from storage around the table, a result,
 * and what a player must have done to craft it. In JSON:
 * <pre>
 * {"type": "masterwork:crafting",
 *  "ingredients": [{}, {"ingredient": {"item": "minecraft:diamond"}, "count": 100000}],
 *  "result": {"id": "minecraft:beacon"},
 *  "requirements": [{"type": "advancement", "advancement": "minecraft:end/kill_dragon"}],
 *  "requirements_description": "Free the End first",
 *  "exclusive": true,
 *  "xp_cost": 5}
 * </pre>
 * The ingredients are the grid's cells in reading order, left to right and top to bottom, as the table's book and
 * recipe viewers lay the recipe out: {@code {}} is a cell left empty, so a recipe can keep vanilla's shape. Matching
 * ignores the layout (ghosts may stand anywhere). {@code requirements} ({@link Requirement}) is optional; {@code requirements_description}, also optional, replaces
 * the lines the requirements would describe themselves with; {@code exclusive}, true unless set false, removes every
 * other recipe for the result ({@link Exclusivity}); {@code xp_cost}, 0 unless set, is levels spent when the craft
 * starts, as the anvil spends them (not in creative). The table does its own counting and matching, so vanilla's
 * crafting methods ({@link #matches}) never match.
 */
public record MasterworkRecipe(List<CountedIngredient> ingredients, List<Integer> cells, ItemStack result,
                               List<Requirement> requirements, Optional<Component> requirementsDescription,
                               boolean exclusive, int xpCost)
        implements Recipe<RecipeInput> {
    /** One ingredient per cell of the table's 3×3 grid */
    public static final int MAX_INGREDIENTS = 9;

    /** The JSON list of cells, empty ones included, as the ingredients and the cell each one is laid out in */
    private record Layout(List<CountedIngredient> ingredients, List<Integer> cells) {
        static Layout of(List<Optional<CountedIngredient>> grid) {
            List<CountedIngredient> ingredients = new ArrayList<>();
            List<Integer> cells = new ArrayList<>();
            for (int cell = 0; cell < grid.size(); cell++) {
                int at = cell;
                grid.get(cell).ifPresent(ingredient -> {
                    ingredients.add(ingredient);
                    cells.add(at);
                });
            }
            return new Layout(List.copyOf(ingredients), List.copyOf(cells));
        }

        List<Optional<CountedIngredient>> grid() {
            int size = cells.isEmpty() ? 0 : cells.get(cells.size() - 1) + 1;
            List<Optional<CountedIngredient>> grid = new ArrayList<>(Collections.nCopies(size, Optional.empty()));
            for (int i = 0; i < ingredients.size(); i++) {
                grid.set(cells.get(i), Optional.of(ingredients.get(i)));
            }
            return grid;
        }
    }

    /** A cell of the JSON list: {@code {}} leaves it empty, anything else must be a counted ingredient */
    private static final Codec<Optional<CountedIngredient>> CELL = new Codec<>() {
        @Override
        public <T> DataResult<Pair<Optional<CountedIngredient>, T>> decode(DynamicOps<T> ops, T input) {
            boolean empty = ops.getMap(input).result().map(map -> map.entries().findAny().isEmpty()).orElse(false);
            if (empty) {
                return DataResult.success(Pair.of(Optional.empty(), ops.empty()));
            }
            return CountedIngredient.CODEC.decode(ops, input).map(pair -> pair.mapFirst(Optional::of));
        }

        @Override
        public <T> DataResult<T> encode(Optional<CountedIngredient> cell, DynamicOps<T> ops, T prefix) {
            return cell.isPresent() ? CountedIngredient.CODEC.encode(cell.get(), ops, prefix) : DataResult.success(ops.emptyMap());
        }
    };

    public static final MapCodec<MasterworkRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        CELL.listOf().validate(MasterworkRecipe::checkIngredients).xmap(Layout::of, Layout::grid).fieldOf("ingredients")
            .forGetter(recipe -> new Layout(recipe.ingredients(), recipe.cells())),
        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MasterworkRecipe::result),
        Requirement.CODEC.listOf().optionalFieldOf("requirements", List.of()).forGetter(MasterworkRecipe::requirements),
        ComponentSerialization.CODEC.optionalFieldOf("requirements_description")
            .forGetter(MasterworkRecipe::requirementsDescription),
        Codec.BOOL.optionalFieldOf("exclusive", true).forGetter(MasterworkRecipe::exclusive),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("xp_cost", 0).forGetter(MasterworkRecipe::xpCost)
    ).apply(instance, (layout, result, requirements, description, exclusive, xpCost) -> new MasterworkRecipe(
        layout.ingredients(), layout.cells(), result, requirements, description, exclusive, xpCost)));

    /**
     * What every player is sent at login and after /reload. Only the ingredients, their cells and the result:
     * requirements are tested on the server, and players get their descriptions and whether they meet them from the
     * table.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, MasterworkRecipe> STREAM_CODEC = StreamCodec.composite(
        CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), MasterworkRecipe::ingredients,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MasterworkRecipe::cells,
        ItemStack.STREAM_CODEC, MasterworkRecipe::result,
        ByteBufCodecs.VAR_INT, MasterworkRecipe::xpCost,
        (ingredients, cells, result, xpCost) -> new MasterworkRecipe(ingredients, cells, result, List.of(), Optional.empty(),
            true, xpCost));

    /**
     * The load errors a pack maker sees in the log, naming what to change. When an entry fails to load, the list
     * codec reports it and passes on the entries that did load, so these checks see only those.
     */
    private static DataResult<List<Optional<CountedIngredient>>> checkIngredients(List<Optional<CountedIngredient>> cells) {
        if (cells.stream().noneMatch(Optional::isPresent)) {
            return DataResult.error(() -> "A Masterwork recipe needs at least one ingredient that loads");
        }
        if (cells.size() > MAX_INGREDIENTS) {
            return DataResult.error(() -> "A Masterwork recipe takes at most " + MAX_INGREDIENTS
                + " entries, one per cell of the table's grid (empty cells included); this one lists " + cells.size());
        }
        return DataResult.success(cells);
    }

    /** Whether {@code player} has the levels the craft spends (any, in creative) */
    public boolean canPay(Player player) {
        return player.getAbilities().instabuild || player.experienceLevel >= xpCost;
    }

    /** Whether {@code player} meets every requirement; a recipe without any is open to everyone */
    public boolean requirementsMet(ServerPlayer player) {
        return requirements.stream().allMatch(requirement -> requirement.test(player));
    }

    /** One line per requirement, or the recipe's own description of them; empty when there are none */
    public List<Component> describeRequirements(MinecraftServer server) {
        if (requirements.isEmpty()) {
            return List.of();
        }
        return requirementsDescription
            .map(List::of)
            .orElseGet(() -> requirements.stream().map(requirement -> requirement.describe(server)).toList());
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    /** Keeps the recipe out of the vanilla recipe book, which has no place for it */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MasterworkRecipes.SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MasterworkRecipes.TYPE.get();
    }

    /** Reads and writes the recipe: from datapack JSON on the server, and over the network to each player */
    public static final class Serializer implements RecipeSerializer<MasterworkRecipe> {
        @Override
        public MapCodec<MasterworkRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MasterworkRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
