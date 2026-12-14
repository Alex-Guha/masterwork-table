/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.jei;

import com.alexguha.masterwork.platform.Ids;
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
import com.alexguha.masterwork.platform.Vanilla;
//? if >=1.21.11 {
/*import com.alexguha.masterwork.client.ClientRecipes;
import com.alexguha.masterwork.network.RecipeView;
import mezz.jei.api.runtime.IJeiRuntime;
*///?}
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI: the table's recipes as a category with the table as its catalyst; with the table open, the "+" button selects a
 * recipe (it moves no item: the table draws from storage), and an item dragged from JEI's list onto a cell places its
 * ghost there. Found by JEI's annotation scan and loaded only when JEI runs.
 */
@JeiPlugin
public class MasterworkJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Ids.of(MasterworkTable.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new MasterworkCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<RecipeHolder<MasterworkRecipe>> recipes = clientRecipes();
        if (recipes == null) {
            return;
        }
        //? if >=1.21.11 {
        /*registered = recipes;
        *///?}
        registration.addRecipes(MasterworkCategory.TYPE, recipes);
    }

    /**
     * The recipes the client knows, in id order: before 1.21.2 the client's recipe manager's (vanilla sends them all);
     * from then on ours alone send them, with the table's recipe list ({@link ClientRecipes})
     */
    private static @Nullable List<RecipeHolder<MasterworkRecipe>> clientRecipes() {
        //? if >=1.21.11 {
        /*List<RecipeHolder<MasterworkRecipe>> recipes = new ArrayList<>(ClientRecipes.all().stream().map(RecipeView::recipe).toList());
        *///?} else if >=1.21 {
        if (Minecraft.getInstance().level == null) {
            return null;
        }
        List<RecipeHolder<MasterworkRecipe>> recipes = new ArrayList<>(
            Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(MasterworkRecipes.TYPE.get()));
        //?} else {
        /*if (Minecraft.getInstance().level == null) {
            return null;
        }
        List<RecipeHolder<MasterworkRecipe>> recipes = new ArrayList<>(Minecraft.getInstance().level.getRecipeManager()
            .getAllRecipesFor(MasterworkRecipes.TYPE.get()).stream().map(RecipeHolder::of).toList());
        *///?}
        recipes.sort(Comparator.comparing(holder -> Vanilla.id(holder).toString()));
        return recipes;
    }

    //? if >=1.21.11 {
    /*/^* The recipes JEI was given, to take back when the server sends others ^/
    private static List<RecipeHolder<MasterworkRecipe>> registered = List.of();
    private static @Nullable IJeiRuntime runtime;

    static {
        // our recipe list can come after JEI has started (it is our own payload, not vanilla's sync): JEI then gets them
        ClientRecipes.onChange(() -> {
            if (runtime != null) {
                List<RecipeHolder<MasterworkRecipe>> recipes = clientRecipes();
                runtime.getRecipeManager().hideRecipes(MasterworkCategory.TYPE, registered);
                runtime.getRecipeManager().addRecipes(MasterworkCategory.TYPE, recipes);
                registered = recipes;
            }
        });
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }
    *///?}

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(MasterworkBlocks.TABLE_ITEM.get()), MasterworkCategory.TYPE);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new Transfer(), MasterworkCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(MasterworkScreen.class, new Ghosts());
        // the screen is as wide as the table's book and panel together, and draws only the panel with the book closed:
        // JEI is told what it draws, so its bookmarks keep the space left of the panel
        registration.addGuiScreenHandler(MasterworkScreen.class, screen -> {
            Rect2i area = screen.shownArea();
            return new IGuiProperties() {
                @Override
                public Class<? extends Screen> screenClass() {
                    return MasterworkScreen.class;
                }

                @Override
                public int guiLeft() {
                    return area.getX();
                }

                @Override
                public int guiTop() {
                    return area.getY();
                }

                @Override
                public int guiXSize() {
                    return area.getWidth();
                }

                @Override
                public int guiYSize() {
                    return area.getHeight();
                }

                @Override
                public int screenWidth() {
                    return screen.width;
                }

                @Override
                public int screenHeight() {
                    return screen.height;
                }
            };
        });
    }

    /** The "+" button: selects the recipe in the open table, as its book does, locked or not, enough items or not */
    private static class Transfer implements IRecipeTransferHandler<MasterworkMenu, RecipeHolder<MasterworkRecipe>> {
        @Override
        public Class<? extends MasterworkMenu> getContainerClass() {
            return MasterworkMenu.class;
        }

        @Override
        public Optional<MenuType<MasterworkMenu>> getMenuType() {
            return Optional.of(MasterworkMenus.TABLE.get());
        }

        @Override
        public RecipeType<RecipeHolder<MasterworkRecipe>> getRecipeType() {
            return MasterworkCategory.TYPE;
        }

        @Override
        public IRecipeTransferError transferRecipe(MasterworkMenu menu, RecipeHolder<MasterworkRecipe> recipe,
                                                   IRecipeSlotsView slots, Player player, boolean maxTransfer,
                                                   boolean doTransfer) {
            if (doTransfer) {
                MasterworkTable.platform().sendToServer(new SelectRecipe(menu.containerId, Optional.of(Vanilla.id(recipe))));
            }
            return null;
        }
    }

    /**
     * An item dragged from JEI's list: each cell of the grid takes its ghost. JEI also asks with {@code doStart} false
     * whenever an item in its list is only hovered, and highlights the targets: the cells are offered only for a drag.
     */
    private static class Ghosts implements IGhostIngredientHandler<MasterworkScreen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(MasterworkScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            Optional<ItemStack> item = ingredient.getItemStack();
            if (!doStart || item.isEmpty() || item.get().isEmpty()) {
                return List.of();
            }
            List<Target<I>> targets = new ArrayList<>();
            for (int cell = 0; cell < MasterworkTableBlockEntity.CELLS; cell++) {
                int target = cell;
                targets.add(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return screen.cellArea(target);
                    }

                    @Override
                    public void accept(I dropped) {
                        MasterworkTable.platform().sendToServer(
                            new PlaceGhost(screen.getMenu().containerId, target, item.get().copyWithCount(1)));
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {
        }
    }
}
