/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rei;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.client.MasterworkScreen;
import com.alexguha.masterwork.client.ViewerRecipes;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.network.PlaceGhost;
import com.alexguha.masterwork.network.SelectRecipe;
import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator;
import me.shedaniel.rei.api.client.registry.screen.DisplayBoundsProvider;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandler;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.util.EntryStacks;
//? if !fabric {
import me.shedaniel.rei.forge.REIPluginClient;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Our REI plugin (client only; on Fabric the {@code rei_client} entrypoint): the table's category, its displays made
 * on demand from the recipes the client knows, the "+" that selects a recipe in the open table, dropping an item from
 * REI's list onto a cell as a ghost, and the screen's drawn area for REI's panels. REI loads this class early, by
 * name: nothing static here may touch our registries.
 */
//? if !fabric {
@REIPluginClient
//?}
public final class MasterworkReiPlugin implements REIClientPlugin {
    static final CategoryIdentifier<MasterworkReiDisplay> CATEGORY =
        CategoryIdentifier.of(Ids.of(MasterworkTable.MODID, "crafting"));

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new MasterworkReiCategory());
        registry.addWorkstations(CATEGORY, EntryStacks.of(MasterworkBlocks.TABLE_ITEM.get()));
    }

    /**
     * No displays registered: a generator makes them each time REI builds a view, from the recipes the client knows
     * then (from 1.21.2 our own payload sends them, which can come after REI has loaded, and REI has no way to reload or
     * remove a display). It also answers for the table itself, as REI's workstation lookup sees only registered ones.
     */
    @Override
    public void registerDisplays(DisplayRegistry registry) {
        registry.registerDisplayGenerator(CATEGORY, new DynamicDisplayGenerator<MasterworkReiDisplay>() {
            @Override
            public Optional<List<MasterworkReiDisplay>> getRecipeFor(EntryStack<?> entry) {
                ItemStack item = item(entry);
                return item.isEmpty() ? Optional.empty()
                    : displays(recipe -> recipe.resultStack().is(item.getItem()));
            }

            @Override
            public Optional<List<MasterworkReiDisplay>> getUsageFor(EntryStack<?> entry) {
                ItemStack item = item(entry);
                if (item.isEmpty()) {
                    return Optional.empty();
                }
                if (item.is(MasterworkBlocks.TABLE_ITEM.get())) {
                    return displays(recipe -> true);
                }
                return displays(recipe -> recipe.ingredients().stream()
                    .map(CountedIngredient::ingredient).anyMatch(ingredient -> ingredient.test(item)));
            }

            @Override
            public Optional<List<MasterworkReiDisplay>> generate(ViewSearchBuilder builder) {
                return builder.getCategories().contains(CATEGORY) ? displays(recipe -> true) : Optional.empty();
            }
        });
    }

    private static Optional<List<MasterworkReiDisplay>> displays(Predicate<MasterworkRecipe> which) {
        List<RecipeHolder<MasterworkRecipe>> recipes = ViewerRecipes.all();
        if (recipes == null) {
            return Optional.empty();
        }
        List<MasterworkReiDisplay> displays = new ArrayList<>();
        for (RecipeHolder<MasterworkRecipe> holder : recipes) {
            if (which.test(holder.value())) {
                displays.add(new MasterworkReiDisplay(holder));
            }
        }
        return displays.isEmpty() ? Optional.empty() : Optional.of(displays);
    }

    /** The item an entry from REI stands for, or nothing (a fluid, say) */
    private static ItemStack item(EntryStack<?> entry) {
        return entry.getType() == VanillaEntryTypes.ITEM ? entry.<ItemStack>castValue() : ItemStack.EMPTY;
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        // the screen is as wide as the table's book and panel together, and draws only the panel with the book closed:
        // REI is told what it draws, so its panels keep the space left of the panel (asked again each frame)
        registry.registerDecider(new DisplayBoundsProvider<MasterworkScreen>() {
            @Override
            public Rectangle getScreenBounds(MasterworkScreen screen) {
                Rect2i area = screen.shownArea();
                return new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight());
            }

            @Override
            public <R extends Screen> boolean isHandingScreen(Class<R> screen) {
                return MasterworkScreen.class.isAssignableFrom(screen);
            }
        });
        registry.registerDraggableStackVisitor(new CellDrop());
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new Select());
    }

    /** The "+": selects the recipe in the open table, as its book does, locked or not, enough items or not */
    private static final class Select implements TransferHandler {
        @Override
        public ApplicabilityResult checkApplicable(Context context) {
            return context.getMenu() instanceof MasterworkMenu && context.getDisplay() instanceof MasterworkReiDisplay
                ? ApplicabilityResult.createApplicable() : ApplicabilityResult.createNotApplicable();
        }

        @Override
        public Result handle(Context context) {
            if (!context.isActuallyCrafting()) {
                return Result.createSuccessful();   // REI only asks how to draw the button
            }
            MasterworkMenu menu = (MasterworkMenu) context.getMenu();
            MasterworkReiDisplay display = (MasterworkReiDisplay) context.getDisplay();
            MasterworkTable.platform().sendToServer(
                new SelectRecipe(menu.containerId, Optional.of(Vanilla.id(display.holder()))));
            return Result.createSuccessful().blocksFurtherHandling(true);   // and REI goes back to the table's screen
        }
    }

    /**
     * An item dragged from REI's list onto a cell of the grid: that cell's ghost. REI asks for the cells only once a
     * drag has started, so they light up then, never on hover
     */
    private static final class CellDrop implements DraggableStackVisitor<MasterworkScreen> {
        @Override
        public <R extends Screen> boolean isHandingScreen(R screen) {
            return screen instanceof MasterworkScreen;
        }

        @Override
        public DraggedAcceptorResult acceptDraggedStack(DraggingContext<MasterworkScreen> context, DraggableStack stack) {
            ItemStack item = item(stack.getStack());
            MasterworkScreen screen = context.getScreen();
            if (item.isEmpty() || context.getCurrentPosition() == null) {
                return DraggedAcceptorResult.PASS;
            }
            for (int cell = 0; cell < MasterworkTableBlockEntity.CELLS; cell++) {
                if (rectangle(screen.cellArea(cell)).contains(context.getCurrentPosition())) {
                    MasterworkTable.platform().sendToServer(
                        new PlaceGhost(screen.getMenu().containerId, cell, item.copyWithCount(1)));
                    return DraggedAcceptorResult.CONSUMED;
                }
            }
            return DraggedAcceptorResult.PASS;
        }

        @Override
        public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<MasterworkScreen> context,
                                                                 DraggableStack stack) {
            if (item(stack.getStack()).isEmpty()) {
                return Stream.empty();
            }
            List<Rectangle> cells = new ArrayList<>();
            for (int cell = 0; cell < MasterworkTableBlockEntity.CELLS; cell++) {
                cells.add(rectangle(context.getScreen().cellArea(cell)));
            }
            return Stream.of(BoundsProvider.ofRectangles(cells));
        }

        private static Rectangle rectangle(Rect2i area) {
            return new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight());
        }
    }
}
