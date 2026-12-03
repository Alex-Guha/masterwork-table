/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.block;

import com.alexguha.masterwork.recipe.GridMatch;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * What a table remembers: its 3×3 grid of ghosts (placeholders, never real items) and the recipe selected, both shared
 * by everyone using it and kept across restarts until a craft clears them; the craft it is working on, and results
 * kept for crafters who left before it finished.
 */
public class MasterworkTableBlockEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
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
    /** The craft under way: the table is busy until it finishes */
    private @Nullable TableCraft crafting;
    /** Crafts finished while their crafter was away, kept for them */
    private final List<TableCraft> waiting = new ArrayList<>();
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

    /** Whether a craft is under way: nobody can use the table until it finishes */
    public boolean busy() {
        return crafting != null;
    }

    public List<TableCraft> waiting() {
        return List.copyOf(waiting);
    }

    /** Starts a craft whose ingredients are taken: it finishes on its own at {@link TableCraft#finishAt()} */
    public void startCraft(TableCraft craft) {
        crafting = craft;
        changed();
    }

    /** Every tick on the server */
    public void serverTick() {
        if (crafting != null && level.getGameTime() >= crafting.finishAt()) {
            finishCraft(false);
        }
    }

    /**
     * Gives the craft's result to its crafter and clears the table. A crafter who is not online gets it the next time
     * they use the table; when the table is going ({@code removed}), it drops instead.
     */
    private void finishCraft(boolean removed) {
        TableCraft craft = crafting;
        crafting = null;
        ServerPlayer crafter = level.getServer().getPlayerList().getPlayer(craft.crafter());
        if (crafter != null) {
            craft.deliver(crafter, worldPosition);
        } else if (removed) {
            drop(craft.result());
        } else {
            waiting.add(craft);
        }
        clear();
    }

    /** Gives a player what the table finished for them while they were away */
    public void deliverWaiting(ServerPlayer player) {
        List<TableCraft> theirs = waiting.stream().filter(craft -> craft.crafter().equals(player.getUUID())).toList();
        if (!theirs.isEmpty()) {
            waiting.removeAll(theirs);
            theirs.forEach(craft -> craft.deliver(player, worldPosition));
            changed();
        }
    }

    /** The table is being broken or replaced: a craft under way finishes now, and what waits drops */
    public void removed() {
        if (crafting != null) {
            finishCraft(true);
        }
        waiting.forEach(craft -> drop(craft.result()));
        waiting.clear();
    }

    private void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
            stack.copy());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, grid.getItems(), registries);
        if (selected != null) {
            tag.putString("Recipe", selected.toString());
        }
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (crafting != null) {
            TableCraft.CODEC.encodeStart(ops, crafting).ifSuccess(craft -> tag.put("Crafting", craft));
        }
        if (!waiting.isEmpty()) {
            TableCraft.CODEC.listOf().encodeStart(ops, waiting).ifSuccess(crafts -> tag.put("Waiting", crafts));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        grid.clearContent();
        ContainerHelper.loadAllItems(tag, grid.getItems(), registries);
        selected = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        crafting = tag.contains("Crafting")
            ? TableCraft.CODEC.parse(ops, tag.get("Crafting")).resultOrPartial(LOGGER::error).orElse(null)
            : null;
        waiting.clear();
        if (tag.contains("Waiting")) {
            TableCraft.CODEC.listOf().parse(ops, tag.get("Waiting")).resultOrPartial(LOGGER::error).ifPresent(waiting::addAll);
        }
    }
}
