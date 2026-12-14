/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.recipe;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.storage.Allocation;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
/*import net.minecraft.world.item.ItemStackTemplate;
*///?}
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
//? if >=1.21.11 {
/*import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
*///?}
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
 *  "xp_cost": 5,
 *  "copy_components_from": 1}
 * </pre>
 * The ingredients are the grid's cells in reading order, left to right and top to bottom, as the table's book and
 * recipe viewers lay the recipe out: {@code {}} is a cell left empty, so a recipe can keep vanilla's shape. Matching
 * ignores the layout (ghosts may stand anywhere). {@code requirements} ({@link Requirement}) is optional; {@code requirements_description}, also optional, replaces
 * the lines the requirements would describe themselves with; {@code exclusive}, true unless set false, removes every
 * other recipe for the result ({@link Exclusivity}); {@code xp_cost}, 0 unless set, is levels spent when the craft
 * starts, as the anvil spends them (not in creative); {@code copy_components_from}, a cell (in the same reading
 * order as {@code ingredients}) holding an ingredient of count 1, carries that item's components (contents, energy,
 * enchantments, name) over to the result, as vanilla's smithing upgrade does, and lets the item be drawn as it is. The table does its own counting and matching, so vanilla's
 * crafting methods ({@link #matches}) never match.
 */
public record MasterworkRecipe(List<CountedIngredient> ingredients, List<Integer> cells,
                               //? if >=26.1 {
                               /*ItemStackTemplate result,
                               *///?} else {
                               ItemStack result,
                               //?}
                               List<Requirement> requirements, Optional<Component> requirementsDescription,
                               boolean exclusive, int xpCost, Optional<Integer> copyComponentsFrom
                               //? if <1.21 {
                               /*, ResourceLocation id
                               *///?}
                               ) implements Recipe<RecipeInput> {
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

    private static final MapCodec<MasterworkRecipe> FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
        CELL.listOf().validate(MasterworkRecipe::checkIngredients).xmap(Layout::of, Layout::grid).fieldOf("ingredients")
            .forGetter(recipe -> new Layout(recipe.ingredients(), recipe.cells())),
        //? if >=26.1 {
        /*ItemStackTemplate.CODEC.fieldOf("result").forGetter(MasterworkRecipe::result),
        *///?} else {
        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MasterworkRecipe::result),
        //?}
        Requirement.CODEC.listOf().optionalFieldOf("requirements", List.of()).forGetter(MasterworkRecipe::requirements),
        ComponentSerialization.CODEC.optionalFieldOf("requirements_description")
            .forGetter(MasterworkRecipe::requirementsDescription),
        Codec.BOOL.optionalFieldOf("exclusive", true).forGetter(MasterworkRecipe::exclusive),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("xp_cost", 0).forGetter(MasterworkRecipe::xpCost),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("copy_components_from")
            .forGetter(MasterworkRecipe::copyComponentsFrom)
    ).apply(instance, (layout, result, requirements, description, exclusive, xpCost, copyFrom) -> new MasterworkRecipe(
        layout.ingredients(), layout.cells(), result, requirements, description, exclusive, xpCost, copyFrom
        //? if <1.21 {
        /*, MasterworkRecipe.UNNAMED   // the serializer names it
        *///?}
    )));

    public static final MapCodec<MasterworkRecipe> CODEC = FIELDS.validate(MasterworkRecipe::checkCopy);

    /**
     * What every player is sent at login and after /reload. Only the ingredients, their cells and the result:
     * requirements are tested on the server, and players get their descriptions and whether they meet them from the
     * table.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, MasterworkRecipe> STREAM_CODEC = StreamCodec.composite(
        CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), MasterworkRecipe::ingredients,
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MasterworkRecipe::cells,
        //? if >=26.1 {
        /*ItemStackTemplate.STREAM_CODEC, MasterworkRecipe::result,
        *///?} else {
        ItemStack.STREAM_CODEC, MasterworkRecipe::result,
        //?}
        ByteBufCodecs.VAR_INT, MasterworkRecipe::xpCost,
        ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), MasterworkRecipe::copyComponentsFrom,
        (ingredients, cells, result, xpCost, copyFrom) -> new MasterworkRecipe(ingredients, cells, result, List.of(),
            Optional.empty(), true, xpCost, copyFrom
            //? if <1.21 {
            /*, MasterworkRecipe.UNNAMED   // the serializer names it
            *///?}
        ));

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

    /** The cell {@code copy_components_from} names must hold an ingredient of count 1: whose components, else? */
    private static DataResult<MasterworkRecipe> checkCopy(MasterworkRecipe recipe) {
        if (recipe.copyComponentsFrom().isEmpty()) {
            return DataResult.success(recipe);
        }
        int cell = recipe.copyComponentsFrom().get();
        int index = recipe.cells().indexOf(cell);
        if (index < 0) {
            return DataResult.error(() -> "copy_components_from names cell " + cell
                + ", which holds no ingredient (cells count from 0, empty ones included)");
        }
        if (recipe.ingredients().get(index).count() != 1) {
            return DataResult.error(() -> "copy_components_from names cell " + cell
                + ": its ingredient must have a count of 1, the one item whose components the result takes");
        }
        return DataResult.success(recipe);
    }

    /** The ingredient whose item's components the result takes, as an index into {@link #ingredients}, or -1 */
    public int copyIngredient() {
        return copyComponentsFrom.map(cells::indexOf).orElse(-1);
    }

    /** How the ingredients would be drawn from a stock: the one whose components carry over, taken as it is */
    public Allocation allocate(Allocation.Stock stock) {
        return Allocation.of(ingredients, stock, copyIngredient());
    }

    /**
     * The result, made from the item taken for {@link #copyIngredient()}: that item's components, then the result's own
     * on top, as vanilla's smithing upgrade does; the plain result without one
     */
    public ItemStack resultFrom(ItemStack source) {
        if (copyComponentsFrom.isEmpty() || source.isEmpty()) {
            return resultStack();
        }
        //? if >=26.1 {
        /*ItemStack made = source.transmuteCopy(result.item().value(), result.count());
        made.applyComponents(result.components());
        *///?} else if >=1.21 {
        ItemStack made = source.transmuteCopy(result.getItem(), result.getCount());
        made.applyComponents(result.getComponentsPatch());
        //?} else {
        /*// before 1.20.5 an item's data is its tag: the source's, the result's own merged on top (the smithing table's way)
        ItemStack made = new ItemStack(result.getItem(), result.getCount());
        if (source.getTag() != null) {
            made.setTag(source.getTag().copy());
        }
        net.minecraft.nbt.CompoundTag own = com.alexguha.masterwork.legacy.Items.ownTag(result);
        if (own != null) {
            made.getOrCreateTag().merge(own);   // not a fresh stack's own Damage:0, which would undo the source's
        }
        *///?}
        return made;
    }

    /**
     * A new stack of the result. From 26.1 a recipe holds its result as a template: items get their components after
     * recipes load, and again at every reload
     */
    public ItemStack resultStack() {
        //? if >=26.1 {
        /*return result.create();
        *///?} else {
        return result.copy();
        //?}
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
    //? if >=26.1 {
    /*public ItemStack assemble(RecipeInput input) {
    *///?} else if >=1.21 {
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
    //?} else {
    /*public ItemStack assemble(RecipeInput input, net.minecraft.core.RegistryAccess registries) {
    *///?}
        return resultStack();
    }

    //? if <1.21.11 {
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }
    //?}

    /** Keeps the recipe out of the vanilla recipe book, which has no place for it */
    @Override
    public boolean isSpecial() {
        return true;
    }

    //? if >=26.1 {
    /*/^* No toast when the recipe is unlocked: the recipe book never lists it ^/
    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    *///?}
    //? if <1.21 {
    /*/^* A recipe's name before 1.20.2 is its own: given by the serializer, which reads it apart ^/
    static final ResourceLocation UNNAMED = Ids.of(com.alexguha.masterwork.MasterworkTable.MODID, "unnamed");

    @Override
    public ResourceLocation getId() {
        return id;
    }

    /^* The recipe under this name ^/
    public MasterworkRecipe withId(ResourceLocation name) {
        return new MasterworkRecipe(ingredients, cells, result, requirements, requirementsDescription, exclusive, xpCost,
            copyComponentsFrom, name);
    }

    *///?}
    @Override
    public RecipeSerializer<MasterworkRecipe> getSerializer() {
        return MasterworkRecipes.SERIALIZER.get();
    }

    @Override
    public RecipeType<MasterworkRecipe> getType() {
        return MasterworkRecipes.TYPE.get();
    }
    //? if >=1.21.11 {

    /*/^* Never placed in a crafting grid by the recipe book ^/
    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    /^* The recipe book never lists it ({@link #isSpecial}); a category is still asked for ^/
    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
    *///?}

    /** Reads and writes the recipe: from datapack JSON on the server, and over the network to each player */
    public static RecipeSerializer<MasterworkRecipe> serializer() {
        //? if >=26.1 {
        /*return new RecipeSerializer<>(CODEC, STREAM_CODEC);
        *///?} else {
        return new Serializer();
        //?}
    }
    //? if <1.21 {

    /*private static final class Serializer implements RecipeSerializer<MasterworkRecipe> {
        @Override
        public MasterworkRecipe fromJson(ResourceLocation id, com.google.gson.JsonObject json) {
            // a JsonParseException: the recipe manager leaves the recipe out and logs why (anything else stops the load)
            com.mojang.serialization.DataResult<MasterworkRecipe> read = CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, json);
            return read.result().orElseThrow(() -> new com.google.gson.JsonParseException(
                read.error().map(com.mojang.serialization.DataResult.PartialResult::message).orElse("unreadable"))).withId(id);
        }

        @Override
        public MasterworkRecipe fromNetwork(ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
            return STREAM_CODEC.decode(new RegistryFriendlyByteBuf(buf)).withId(id);
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, MasterworkRecipe recipe) {
            STREAM_CODEC.encode(new RegistryFriendlyByteBuf(buf), recipe);
        }
    }
    *///?} else if <26.1 {

    private static final class Serializer implements RecipeSerializer<MasterworkRecipe> {
        @Override
        public MapCodec<MasterworkRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MasterworkRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
    //?}
}
