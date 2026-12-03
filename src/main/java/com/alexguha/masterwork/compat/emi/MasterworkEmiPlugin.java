/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.emi;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.client.MasterworkScreen;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.menu.MasterworkMenus;
import com.alexguha.masterwork.network.PlaceGhost;
import com.alexguha.masterwork.network.SelectRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * EMI: the table's recipes as their own category, with the table as its workstation; with the table open, EMI's "+"
 * selects a recipe (it moves no item), and an item dragged from EMI's list onto a cell places its ghost there. EMI shows
 * our JEI plugin only alongside JEI, and skips it for a namespace with its own EMI plugin, so this replaces it. Found by
 * EMI's annotation scan and loaded only when EMI runs.
 */
@EmiEntrypoint
public class MasterworkEmiPlugin implements EmiPlugin {
    static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "crafting"),
        EmiStack.of(MasterworkBlocks.TABLE_ITEM.get()));

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(MasterworkBlocks.TABLE_ITEM.get()));
        List<RecipeHolder<MasterworkRecipe>> recipes =
            new ArrayList<>(registry.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get()));
        recipes.sort(Comparator.comparing(holder -> holder.id().toString()));
        recipes.forEach(holder -> registry.addRecipe(new MasterworkEmiRecipe(holder)));

        registry.addRecipeHandler(MasterworkMenus.TABLE.get(), new Select());
        registry.addDragDropHandler(MasterworkScreen.class, (screen, ingredient, x, y) -> {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            ItemStack item = stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(0).getItemStack();
            if (item.isEmpty()) {
                return false;
            }
            for (int cell = 0; cell < MasterworkTableBlockEntity.CELLS; cell++) {
                if (screen.cellArea(cell).contains(x, y)) {
                    MasterworkTable.platform().sendToServer(
                        new PlaceGhost(screen.getMenu().containerId, cell, item.copyWithCount(1)));
                    return true;
                }
            }
            return false;
        });
        try {
            addBounds(registry);
        } catch (LinkageError e) {
            // EMI before 1.1.23 has no screen bounds providers: it takes the screen's whole width, book space included
        }
    }

    /** The screen is as wide as book and panel, and draws only the panel with the book closed */
    private static void addBounds(EmiRegistry registry) {
        registry.addScreenBoundsProvider(MasterworkScreen.class, screen -> {
            Rect2i area = screen.shownArea();
            return new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight());
        });
    }

    /**
     * EMI's "+": selects the recipe in the open table, as its book does, locked or short of items; it moves nothing,
     * the table draws from storage when the player crafts
     */
    private static final class Select implements EmiRecipeHandler<MasterworkMenu> {
        @Override
        public EmiPlayerInventory getInventory(AbstractContainerScreen<MasterworkMenu> screen) {
            // not EmiPlayerInventory.of: with a handler on the open screen it asks the handler, this method, again
            return new EmiPlayerInventory(Minecraft.getInstance().player);
        }

        @Override
        public boolean supportsRecipe(EmiRecipe recipe) {
            return recipe instanceof MasterworkEmiRecipe;
        }

        @Override
        public boolean alwaysDisplaySupport(EmiRecipe recipe) {
            return true;
        }

        @Override
        public boolean canCraft(EmiRecipe recipe, EmiCraftContext<MasterworkMenu> context) {
            // "+" selects any recipe; EMI's craftables list shows only what the server counted craftable
            return context.getType() != EmiCraftContext.Type.CRAFTABLE
                || context.getScreenHandler().state().craftable().contains(recipe.getId());
        }

        @Override
        public boolean craft(EmiRecipe recipe, EmiCraftContext<MasterworkMenu> context) {
            MasterworkTable.platform().sendToServer(
                new SelectRecipe(context.getScreenHandler().containerId, Optional.of(recipe.getId())));
            Minecraft.getInstance().setScreen(context.getScreen());
            return true;
        }
    }
}
