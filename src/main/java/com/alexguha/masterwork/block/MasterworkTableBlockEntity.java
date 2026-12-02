/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.recipe.GridMatch;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What a table remembers: its 3×3 grid of ghosts (placeholders, never real items) and the recipe selected, both shared
 * by everyone using it and kept across restarts until a craft clears them.
 */
public class MasterworkTableBlockEntity extends BlockEntity {
    /** How far around the table storage counts: a cube of 17 blocks a side, like a beacon's */
    public static final int RADIUS = 8;
    public static final int CELLS = 9;

    /** The ghosts, one item each. Not a Container of the block entity, so hoppers and pipes never see it. */
    private final SimpleContainer grid = new SimpleContainer(CELLS) {
        @Override
        public void setChanged() {
            super.setChanged();
            MasterworkTableBlockEntity.this.changed();
        }
    };
    private @Nullable ResourceLocation selected;
    /** Counts every change, so that each open menu can tell when to send its player the new state */
    private int changes;

    public MasterworkTableBlockEntity(BlockPos pos, BlockState state) {
        super(MasterworkBlocks.TABLE_ENTITY.get(), pos, state);
    }

    public SimpleContainer grid() {
        return grid;
    }

    public int changes() {
        return changes;
    }

    private void changed() {
        changes++;
        setChanged();
    }

    /** The recipe selected, if it still exists (a /reload can remove it) */
    public Optional<RecipeHolder<MasterworkRecipe>> selectedRecipe() {
        if (selected == null || level == null) {
            return Optional.empty();
        }
        return recipes().stream().filter(recipe -> recipe.id().equals(selected)).findFirst();
    }

    private List<RecipeHolder<MasterworkRecipe>> recipes() {
        return level.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get());
    }

    /** Selects a recipe from the list (or JEI): its ingredients fill the grid in the recipe's own order */
    public void select(RecipeHolder<MasterworkRecipe> recipe) {
        grid.clearContent();
        List<Ingredient> ingredients = recipe.value().ingredients().stream().map(counted -> counted.ingredient()).toList();
        for (int cell = 0; cell < ingredients.size(); cell++) {
            ItemStack[] items = ingredients.get(cell).getItems();
            grid.setItem(cell, items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(1));
        }
        selected = recipe.id();
        changed();
    }

    /** Deselects the recipe and empties the grid: after a craft, or when the player asks */
    public void clear() {
        grid.clearContent();
        selected = null;
        changed();
    }

    /**
     * After a player placed or removed a ghost: a selected recipe the ghosts no longer fit is deselected (the ghosts
     * stay, as a filter); with none selected, ghosts that are exactly one recipe's ingredients select it, where they are.
     * Never one of two recipes with the same ingredients: the player picks from the list.
     */
    public void ghostsChanged() {
        List<ItemStack> ghosts = grid.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
        Optional<RecipeHolder<MasterworkRecipe>> current = selectedRecipe();
        if (current.isPresent() && !GridMatch.exactly(ghosts, current.get().value().ingredients())) {
            selected = null;
        }
        if (selectedRecipe().isEmpty() && !ghosts.isEmpty()) {
            List<RecipeHolder<MasterworkRecipe>> fitting = recipes().stream()
                .filter(recipe -> GridMatch.exactly(ghosts, recipe.value().ingredients()))
                .toList();
            selected = fitting.size() == 1 ? fitting.get(0).id() : null;
        }
        changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, grid.getItems(), registries);
        if (selected != null) {
            tag.putString("Recipe", selected.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        grid.clearContent();
        ContainerHelper.loadAllItems(tag, grid.getItems(), registries);
        selected = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
    }
}
