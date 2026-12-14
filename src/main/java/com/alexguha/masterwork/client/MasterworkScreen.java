/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.network.CraftRecipe;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.network.SelectRecipe;
import com.alexguha.masterwork.network.TableState;
import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.GridMatch;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//? if >=26.4 {
/*import net.minecraft.client.gui.components.inventory.SlotWidget;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}

/**
 * The table's screen. On the left, behind vanilla's green book button, a recipe book in vanilla's style: a search box, a toggle for craftable recipes only,
 * and pages of tiles, green when the player can craft the recipe now and red when not. On the right the table's panel,
 * the size of vanilla's crafting table screen: the grid of ghosts centred above the player's inventory, each ghost of
 * the selected recipe showing the count it takes (red when the player has fewer), Craft and Clear on its right. The book's art is vanilla's own, read from the game's resources.
 */
public class MasterworkScreen extends AbstractContainerScreen<MasterworkMenu> {
    private static final ResourceLocation BOOK = ResourceLocation.withDefaultNamespace("textures/gui/recipe_book.png");
    private static final int BOOK_WIDTH = 147;
    private static final int BOOK_HEIGHT = 166;
    private static final ResourceLocation TILE_CRAFTABLE = ResourceLocation.withDefaultNamespace("recipe_book/slot_craftable");
    private static final ResourceLocation TILE_UNCRAFTABLE = ResourceLocation.withDefaultNamespace("recipe_book/slot_uncraftable");
    /** The filter's button showing craftable recipes only, and all: vanilla's book's */
    private static final WidgetSprites FILTER_ON_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("recipe_book/filter_enabled"),
        ResourceLocation.withDefaultNamespace("recipe_book/filter_enabled"),
        ResourceLocation.withDefaultNamespace("recipe_book/filter_enabled_highlighted"));
    private static final WidgetSprites FILTER_OFF_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("recipe_book/filter_disabled"),
        ResourceLocation.withDefaultNamespace("recipe_book/filter_disabled"),
        ResourceLocation.withDefaultNamespace("recipe_book/filter_disabled_highlighted"));
    private static final WidgetSprites PAGE_FORWARD_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("recipe_book/page_forward"),
        ResourceLocation.withDefaultNamespace("recipe_book/page_forward_highlighted"));
    private static final WidgetSprites PAGE_BACKWARD_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("recipe_book/page_backward"),
        ResourceLocation.withDefaultNamespace("recipe_book/page_backward_highlighted"));
    /** The tiles, as vanilla's book lays them out: 5 across, 4 down, 25 pixels apart */
    private static final int TILES_X = 11;
    private static final int TILES_Y = 31;
    private static final int TILE = 25;
    private static final int COLUMNS = 5;
    private static final int TILES_PER_PAGE = 20;

    private static final int PANEL_X = MasterworkMenu.PANEL_X;
    /** The anvil's colours for a cost the player can pay, and one they can't */
    private static final int XP_GREEN = 0xFF80FF20;
    private static final int XP_RED = 0xFFFF6060;
    /** The table's own panel, the size of vanilla's crafting table screen */
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;
    private static final int GRID_SIZE = 3 * 18;
    /** The Craft and Clear buttons, stacked right of the grid, the size of vanilla's book button; the book's on its left */
    private static final int ACTIONS_X = MasterworkMenu.GRID_X + GRID_SIZE + 4;
    private static final int BOOK_BUTTON_X = MasterworkMenu.GRID_X - 4 - 20;
    private static final WidgetSprites CRAFT_SPRITES = new WidgetSprites(
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/craft"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/craft_disabled"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/craft_highlighted"));
    private static final WidgetSprites CLEAR_SPRITES = new WidgetSprites(
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/clear"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/clear_disabled"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/clear_highlighted"));

    /** Whether the book shows craftable recipes only: kept while the game runs, as vanilla's book keeps it */
    private static boolean craftableOnly;
    /** Whether the book is open: closed at first, as vanilla's, then as the player left it while the game runs */
    private static boolean bookOpen;

    private ImageButton craftButton;
    private ImageButton clearButton;
    private ImageButton bookButton;
    /** Whether the book shows in this screen: open, and its button not taken away by a mod that removes recipe books */
    private boolean bookShown;
    private @Nullable EditBox searchBox;
    /** The filter: one button per state, the other hidden (vanilla's toggle widget is gone from 1.21.6 on) */
    private ImageButton filterOnButton;
    private ImageButton filterOffButton;
    private ImageButton forwardButton;
    private ImageButton backButton;
    private int page;
    /** The selection the book last turned to: a new one turns the book to its page */
    private Optional<ResourceLocation> shownSelection = Optional.empty();
    /**
     * For each cell of the grid, the ingredient of {@link #cellsRecipe} its ghost stands for, or -1; worked out again
     * whenever the selection or the grid differs from {@link #cellsRecipe} and {@link #cellsGrid}, which can change
     * between ticks (the table's state and its grid reach the client separately)
     */
    private final int[] ingredientOfCell = new int[9];
    private @Nullable RecipeView cellsRecipe;
    private List<ItemStack> cellsGrid = List.of();
    /** The cells this drag has set a ghost in */
    private final Set<Integer> draggedCells = new HashSet<>();

    public MasterworkScreen(MasterworkMenu menu, Inventory inventory, Component title) {
        //? if >=26.1 {
        /*super(menu, inventory, title, PANEL_X + PANEL_WIDTH, PANEL_HEIGHT);
        *///?} else {
        super(menu, inventory, title);
        imageWidth = PANEL_X + PANEL_WIDTH;
        imageHeight = PANEL_HEIGHT;
        //?}
        titleLabelX = PANEL_X + 8;
        inventoryLabelX = MasterworkMenu.INVENTORY_X;
        inventoryLabelY = MasterworkMenu.INVENTORY_Y - 11;
    }

    /**
     * Lays the screen out: the table's panel centred with the book closed, the book and panel centred together with it
     * open, as vanilla's crafting screen does. The book's button is vanilla's own, its sprites
     * {@link RecipeBookComponent#RECIPE_BUTTON_SPRITES}: mods that hide or remove the crafting table's book button
     * recognise it by them, and take ours away too, the book with it.
     */
    @Override
    protected void init() {
        super.init();
        String search = searchBox == null ? "" : searchBox.getValue();
        searchBox = null;
        bookButton = new ImageButton(0, 0, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, button -> {
            bookOpen = !bookOpen;
            rebuildWidgets();
        });
        // not the value it returns: mods that remove the recipe book's button make it return null, not the button
        addRenderableWidget(bookButton);
        bookShown = bookOpen && Gui.shown(bookButton) && children().contains(bookButton);
        titleLabelX = MasterworkMenu.GRID_X + GRID_SIZE / 2 - font.width(title) / 2;   // centred over the grid
        leftPos = bookShown ? (width - imageWidth) / 2 : (width - PANEL_WIDTH) / 2 - PANEL_X;
        //? if >=26.4 {
        /*updateScreenPositions();   // the slot widgets super.init() placed for the centred position
        *///?}
        bookButton.setPosition(leftPos + BOOK_BUTTON_X, topPos + MasterworkMenu.GRID_Y + 17);
        craftButton = addRenderableWidget(new ImageButton(leftPos + ACTIONS_X, topPos + MasterworkMenu.GRID_Y + 6, 20, 18,
            CRAFT_SPRITES, button -> MasterworkTable.platform().sendToServer(new CraftRecipe(menu.containerId)),
            Component.translatable("masterwork.menu.craft")));
        clearButton = addRenderableWidget(new ImageButton(leftPos + ACTIONS_X, topPos + MasterworkMenu.GRID_Y + 28, 20, 18,
            CLEAR_SPRITES, button -> select(Optional.empty()), Component.translatable("masterwork.menu.clear")));

        updateTable();   // now, not at the next tick: the buttons would show enabled for a frame
        if (bookShown) {
            initBook(search);
        }
    }

    private void initBook(String search) {
        searchBox = addRenderableWidget(new EditBox(font, leftPos + 25, topPos + 13, 81, font.lineHeight + 5,
            Component.translatable("itemGroup.search")));
        searchBox.setMaxLength(50);
        searchBox.setTextColor(0xFFFFFFFF);
        searchBox.setValue(search);
        searchBox.setHint(Component.translatable("gui.recipebook.search_hint")
            .withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
        searchBox.setResponder(text -> page = 0);

        Button.OnPress toggle = button -> {
            craftableOnly = !craftableOnly;
            page = 0;
            updateFilter();
        };
        filterOnButton = addRenderableWidget(new ImageButton(leftPos + 110, topPos + 12, 26, 16, FILTER_ON_SPRITES, toggle));
        filterOffButton = addRenderableWidget(new ImageButton(leftPos + 110, topPos + 12, 26, 16, FILTER_OFF_SPRITES, toggle));
        filterOnButton.setTooltip(Tooltip.create(Component.translatable("gui.recipebook.toggleRecipes.craftable")));
        filterOffButton.setTooltip(Tooltip.create(Component.translatable("gui.recipebook.toggleRecipes.all")));
        updateFilter();

        forwardButton = addRenderableWidget(new ImageButton(leftPos + 93, topPos + 137, 12, 17, PAGE_FORWARD_SPRITES,
            button -> page++));
        backButton = addRenderableWidget(new ImageButton(leftPos + 38, topPos + 137, 12, 17, PAGE_BACKWARD_SPRITES,
            button -> page--));
        updatePages();
    }

    /**
     * Keeps the page within the book, turns it to a newly selected recipe, and shows the arrows that lead somewhere: at
     * once when the book opens, then each tick
     */
    private void updatePages() {
        List<RecipeView> listed = listed();
        Optional<ResourceLocation> selected = state().selected();
        if (!selected.equals(shownSelection)) {
            shownSelection = selected;
            for (int i = 0; i < listed.size(); i++) {
                if (selected.equals(Optional.of(listed.get(i).id()))) {
                    page = i / TILES_PER_PAGE;
                }
            }
        }
        int pages = pages(listed);
        page = Math.max(0, Math.min(page, pages - 1));
        Gui.show(forwardButton, pages > 1 && page < pages - 1);
        Gui.show(backButton, pages > 1 && page > 0);
    }

    /** Shows the filter's button for its state: craftable recipes only, or all */
    private void updateFilter() {
        Gui.show(filterOnButton, craftableOnly);
        Gui.show(filterOffButton, !craftableOnly);
    }

    private void select(Optional<ResourceLocation> recipe) {
        MasterworkTable.platform().sendToServer(new SelectRecipe(menu.containerId, recipe));
    }

    private TableState state() {
        return menu.state();
    }

    private Optional<RecipeView> selected() {
        return state().selected().flatMap(ClientRecipes::byId);
    }

    private boolean locked(RecipeView recipe) {
        return state().locked().contains(recipe.id());
    }

    private boolean craftable(RecipeView recipe) {
        return state().craftable().contains(recipe.id());
    }

    /** Whether the player has every ingredient of the selected recipe, as the server last counted */
    /** Whether the player has the levels the recipe spends (any, in creative), as the anvil asks */
    private boolean canPay(RecipeView recipe) {
        return minecraft.player.getAbilities().instabuild || minecraft.player.experienceLevel >= recipe.xpCost();
    }

    /** The levels a recipe spends, in the anvil's green, or its red when the player is short; null for none */
    private @Nullable Component costLine(RecipeView recipe) {
        if (recipe.xpCost() <= 0) {
            return null;
        }
        return Component.translatable(recipe.xpCost() == 1 ? "masterwork.menu.xp_cost.one" : "masterwork.menu.xp_cost",
            recipe.xpCost()).withColor(canPay(recipe) ? XP_GREEN : XP_RED);
    }

    /** The title and the inventory's label, and the selected recipe's cost at the right of the inventory's */
    @Override
    //? if >=26.4 {
    /*protected void renderLabels(GuiGraphics graphics) {
        super.renderLabels(graphics);
    *///?} else {
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
    //?}
        Component cost = selected().map(this::costLine).orElse(null);
        if (cost != null) {
            graphics.drawString(font, cost, PANEL_X + PANEL_WIDTH - 8 - font.width(cost), inventoryLabelY, 0xFFFFFFFF, true);
        }
    }

    private boolean enough(RecipeView recipe) {
        List<Long> available = state().available();
        if (available.size() != recipe.ingredients().size()) {
            return false;
        }
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i) < recipe.ingredients().get(i).count()) {
                return false;
            }
        }
        return true;
    }

    private List<ItemStack> ghosts() {
        List<ItemStack> ghosts = new ArrayList<>();
        for (int cell = 0; cell < 9; cell++) {
            ItemStack ghost = menu.getSlot(cell).getItem();
            if (!ghost.isEmpty()) {
                ghosts.add(ghost);
            }
        }
        return ghosts;
    }

    private String search() {
        return searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
    }

    /**
     * The book's recipes: those whose name has the search text, craftable ones only when the toggle is on, and, while no
     * recipe is selected, those the ghosts placed so far could be part of; the selected recipe always. A selected
     * recipe's ghosts are that recipe, not a filter: choosing one in the book leaves the others listed, as vanilla's does
     */
    private List<RecipeView> listed() {
        List<ItemStack> ghosts = ghosts();
        Optional<ResourceLocation> selected = state().selected();
        String search = search();
        return ClientRecipes.all().stream()
            .filter(recipe -> selected.equals(Optional.of(recipe.id()))
                || (selected.isPresent() || ghosts.isEmpty() || GridMatch.usesAll(ghosts, recipe.ingredients()))
                    && (search.isEmpty() || recipe.result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(search))
                    && (!craftableOnly || craftable(recipe)))
            .toList();
    }

    private int pages(List<RecipeView> recipes) {
        return Math.max(1, (recipes.size() + TILES_PER_PAGE - 1) / TILES_PER_PAGE);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateTable();
        if (bookShown) {
            updatePages();
        }
    }

    /**
     * The Craft and Clear buttons from the table's state (no tooltips: the icons say what they do, the ghosts' counts and
     * the book what is missing), and which ingredient each ghost stands for
     */
    private void updateTable() {
        Optional<RecipeView> selected = selected();
        craftButton.active = selected.isPresent() && !locked(selected.get()) && enough(selected.get())
            && canPay(selected.get());
        clearButton.active = selected.isPresent() || !ghosts().isEmpty();
    }

    /**
     * The selected recipe's ingredient a cell's ghost stands for, as of now: with {@link #cellsRecipe}, the recipe it
     * belongs to, or none
     */
    private Optional<CountedIngredient> ingredientOf(int cell) {
        RecipeView selected = selected().orElse(null);
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            grid.add(menu.getSlot(i).getItem());
        }
        if (selected != cellsRecipe || !ItemStack.listMatches(grid, cellsGrid)) {
            cellsRecipe = selected;
            cellsGrid = grid.stream().map(ItemStack::copy).toList();
            Arrays.fill(ingredientOfCell, -1);
            if (selected != null) {
                int[] cells = GridMatch.cells(grid, selected.ingredients());
                for (int i = 0; i < cells.length; i++) {
                    if (!grid.get(cells[i]).isEmpty()) {
                        ingredientOfCell[cells[i]] = i;
                    }
                }
            }
        }
        int ingredient = ingredientOfCell[cell];
        return ingredient < 0 ? Optional.empty() : Optional.of(cellsRecipe.ingredients().get(ingredient));
    }

    /** The index of a cell's ingredient in the selected recipe, or -1 ({@link #ingredientOf} first) */
    private int ingredientIndexOf(int cell) {
        return ingredientOf(cell).isPresent() ? ingredientOfCell[cell] : -1;
    }

    /** How many of a cell's ingredient the player can draw, as the server last counted */
    private long available(int ingredient) {
        List<Long> available = state().available();
        return ingredient < available.size() ? available.get(ingredient) : 0;
    }

    //? if >=26.4 {
    /*@Override
    public void extractRenderState(GuiGraphics graphics) {
        super.extractRenderState(graphics);   // the slots' tooltips included
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    *///?} else if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);   // the hovered slot's tooltip included
    *///?} else {
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    //?}
        List<Component> tooltip = tooltipAt(mouseX - leftPos, mouseY - topPos);
        if (!tooltip.isEmpty()) {
            Gui.tooltip(graphics, font, tooltip, mouseX, mouseY);
        }
    }

    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphics graphics) {
        super.extractBackground(graphics);   // the dimmed world behind
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    *///?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);   // the dimmed world behind
    *///?} else {
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    //?}
        Gui.push(graphics, leftPos, topPos);
        panel(graphics, PANEL_X, 0, PANEL_WIDTH, imageHeight);
        for (Slot slot : menu.slots) {
            sunken(graphics, slot.x - 1, slot.y - 1, 18, 18);
        }
        if (bookShown) {
            Gui.blit(graphics, BOOK, 0, 0, 1, 1, BOOK_WIDTH, BOOK_HEIGHT);
            renderBook(graphics, mouseX - leftPos, mouseY - topPos);
        }
        Gui.pop(graphics);
    }

    private void renderBook(GuiGraphics graphics, int mouseX, int mouseY) {
        List<RecipeView> recipes = listed();
        if (recipes.isEmpty()) {
            if (!ghosts().isEmpty()) {
                graphics.drawWordWrap(font, Component.translatable("masterwork.menu.no_recipes"), TILES_X + 2,
                    TILES_Y + 4, COLUMNS * TILE - 4, 0xFFE0E0E0);
            }
            return;
        }
        Optional<ResourceLocation> selected = state().selected();
        for (int i = 0; i < TILES_PER_PAGE && page * TILES_PER_PAGE + i < recipes.size(); i++) {
            RecipeView recipe = recipes.get(page * TILES_PER_PAGE + i);
            int x = TILES_X + i % COLUMNS * TILE;
            int y = TILES_Y + i / COLUMNS * TILE;
            Gui.sprite(graphics, craftable(recipe) ? TILE_CRAFTABLE : TILE_UNCRAFTABLE, x, y, TILE, TILE);
            graphics.renderItem(recipe.result(), x + 4, y + 4);
            if (locked(recipe)) {
                // greyed: what the player works towards, shown but not yet theirs to craft
                Gui.overlay(graphics, x + 1, y + 1, x + TILE - 1, y + TILE - 1, 0xA0303030);
            }
            if (selected.equals(Optional.of(recipe.id()))) {
                graphics.renderOutline(x, y, TILE, TILE, 0xFFFFFFFF);
            } else if (mouseX >= x && mouseX < x + TILE && mouseY >= y && mouseY < y + TILE) {
                Gui.overlay(graphics, x + 1, y + 1, x + TILE - 1, y + TILE - 1, 0x40FFFFFF);
            }
        }
        int pages = pages(recipes);
        if (pages > 1) {
            String text = (page + 1) + "/" + pages;
            graphics.drawString(font, text, 73 - font.width(text) / 2, 141, 0xFFFFFFFF, false);
        }
    }

    /** The book's tile under the mouse (relative to the screen's corner), if any */
    private Optional<RecipeView> tileAt(int x, int y) {
        if (!bookShown || x < TILES_X || x >= TILES_X + COLUMNS * TILE || y < TILES_Y || y >= TILES_Y + TILES_PER_PAGE / COLUMNS * TILE) {
            return Optional.empty();
        }
        int index = page * TILES_PER_PAGE + (y - TILES_Y) / TILE * COLUMNS + (x - TILES_X) / TILE;
        List<RecipeView> recipes = listed();
        return index < recipes.size() ? Optional.of(recipes.get(index)) : Optional.empty();
    }

    /** The tooltip for the book's tile under the mouse (relative to the screen's corner) */
    private List<Component> tooltipAt(int x, int y) {
        List<Component> lines = new ArrayList<>();
        Optional<RecipeView> tile = tileAt(x, y);
        if (tile.isPresent()) {
            lines.add(tile.get().result().getHoverName());
            Component cost = costLine(tile.get());
            if (cost != null) {
                lines.add(cost);
            }
            requirementLines(tile.get(), lines);
            return lines;
        }
        return lines;
    }

    /** A ghost's tooltip: its item, and for the selected recipe how many the player has of how many it takes */
    List<Component> ghostTooltip(Slot slot) {
        List<Component> lines = new ArrayList<>();
        lines.add(shownGhost(slot).getHoverName());
        Optional<CountedIngredient> ingredient = ingredientOf(slot.index);
        if (ingredient.isPresent()) {
            long need = ingredient.get().count();
            long have = available(ingredientIndexOf(slot.index));
            lines.add(Component.translatable("masterwork.menu.have_need",
                String.format(Locale.ROOT, "%,d", have), String.format(Locale.ROOT, "%,d", need))
                .withStyle(have >= need ? ChatFormatting.GREEN : ChatFormatting.RED));
            if (selected().map(recipe -> recipe.copyIngredient() == ingredientIndexOf(slot.index)).orElse(false)) {
                lines.add(Component.translatable("masterwork.menu.carries_over").withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }
    //? if <26.4 {

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        if (menu.getCarried().isEmpty() && hoveredSlot instanceof MasterworkMenu.GhostSlot && hoveredSlot.hasItem()) {
            Gui.tooltip(graphics, font, ghostTooltip(hoveredSlot), x, y);
            return;
        }
        super.renderTooltip(graphics, x, y);
    }
    //?}
    //? if >=26.4 {

    /*/^* The grid's cells draw their ghosts and give their tooltips ({@link GhostSlotWidget}) ^/
    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(slot instanceof MasterworkMenu.GhostSlot
                ? new GhostSlotWidget(this, slot, minecraft, imageWidth, leftPos, topPos)
                : new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, SlotWidget.defaultTooltip(minecraft)));
        }
        setSlotWidgets(widgets);
    }
    *///?}

    private void requirementLines(RecipeView recipe, List<Component> lines) {
        if (recipe.requirements().isEmpty()) {
            return;
        }
        boolean locked = locked(recipe);
        lines.add(Component.translatable(locked ? "masterwork.menu.requires" : "masterwork.menu.requirements_met")
            .withStyle(locked ? ChatFormatting.RED : ChatFormatting.GREEN));
        for (Component requirement : recipe.requirements()) {
            lines.add(Component.literal("  ").append(requirement).withStyle(ChatFormatting.GRAY));
        }
    }

    //? if >=1.21.11 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return clicked(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return clicked(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }
    //?}

    /** A click on a tile of the book selects its recipe; true if the click was the book's */
    private boolean clicked(double mouseX, double mouseY, int button) {
        draggedCells.clear();
        if (searchBox != null && getFocused() == searchBox && !searchBox.isMouseOver(mouseX, mouseY)) {
            // through the screen, which keeps which child has the focus: unfocused behind its back, the box would
            // count as focused still, and a click back on it would not give it the focus again
            setFocused(null);
        }
        Optional<RecipeView> tile = tileAt((int) mouseX - leftPos, (int) mouseY - topPos);
        if (button == InputConstants.MOUSE_BUTTON_LEFT && tile.isPresent()) {
            ResourceLocation id = tile.get().id();
            // clicking the selected recipe again deselects it and empties the grid
            select(state().selected().equals(Optional.of(id)) ? Optional.empty() : Optional.of(id));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        if (bookShown && x >= 0 && x < BOOK_WIDTH && y >= 0 && y < BOOK_HEIGHT) {
            page -= (int) Math.signum(scrollY);   // containerTick keeps it within the pages
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * Dragging an item across the grid sets its ghost in each cell the cursor enters, as a drag spreads a stack over
     * slots. Vanilla's drag skips the cells (nothing can be placed in them); the release clicks the last one again, which
     * changes nothing.
     */
    //? if >=1.21.11 {
    /*@Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        dragged(event.button());
        return super.mouseDragged(event, dragX, dragY);
    }
    *///?} else {
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        dragged(button);
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }
    //?}

    private void dragged(int button) {
        // the button's number, never a literal: from 26.1 mouse buttons are numbered from 1, left being 1 and right 3
        boolean placing = button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT;
        Slot hovered = hoveredSlot();
        if (placing && !menu.getCarried().isEmpty() && hovered instanceof MasterworkMenu.GhostSlot
                && draggedCells.add(hovered.index)) {
            //? if >=26.4 {
            /*slotClicked(getHoveredSlot(), hovered.index, 0, ClickType.PICKUP);
            *///?} else {
            slotClicked(hovered, hovered.index, 0, ClickType.PICKUP);
            //?}
        }
    }

    /** The slot under the mouse, if any */
    private @Nullable Slot hoveredSlot() {
        //? if >=26.4 {
        /*SlotWidget widget = getHoveredSlot();
        return widget == null ? null : widget.slot();
        *///?} else {
        return hoveredSlot;
        //?}
    }

    /** While the search box has the focus, every key but Escape is the box's: E types an e rather than closing */
    //? if >=1.21.11 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        if (searchBox != null && searchBox.isFocused() && event.key() != InputConstants.KEY_ESCAPE) {
            searchBox.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    //?}

    /** With the book closed, its place left of the panel is outside: a click there drops what the cursor holds */
    @Override
    //? if >=26.4 {
    /*protected boolean hasClickedOutside(double mouseX, double mouseY) {
        int left = leftPos;
        int top = topPos;
    *///?} else if >=1.21.11 {
    /*protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
    *///?} else {
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
    //?}
        int start = left + (bookShown ? 0 : PANEL_X);
        return mouseX < start || mouseY < top || mouseX >= left + imageWidth || mouseY >= top + imageHeight;
    }

    //? if >=1.21.11 && <26.4 {
    /*@Override
    protected void renderSlot(GuiGraphics graphics, Slot slot, int mouseX, int mouseY) {
        if (!drawGhost(graphics, slot, slot.x, slot.y)) {
            super.renderSlot(graphics, slot, mouseX, mouseY);
        }
    }
    *///?} else if <1.21.11 {
    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (!drawGhost(graphics, slot, slot.x, slot.y)) {
            super.renderSlot(graphics, slot);
        }
    }
    //?}

    /**
     * A ghost is drawn faded, like the recipe book's: an item the table will draw, not one in it; at {@code (x, y)},
     * where the slot's item goes. False for any other slot, which draws as usual
     */
    boolean drawGhost(GuiGraphics graphics, Slot slot, int x, int y) {
        if (!(slot instanceof MasterworkMenu.GhostSlot) || !slot.hasItem()) {
            return false;
        }
        int ingredient = ingredientIndexOf(slot.index);
        long need = ingredientOf(slot.index).map(counted -> (long) counted.count()).orElse(0L);
        if (need == 1 && available(ingredient) < 1) {
            // a single item has no count to turn red: its cell is, under the item, as the recipe book's
            graphics.fill(x, y, x + 16, y + 16, 0x30FF0000);
        }
        graphics.renderFakeItem(shownGhost(slot), x, y);
        Gui.ghostOverlay(graphics, x, y, x + 16, y + 16, 0x60FFFFFF);
        if (need > 1) {
            // what the recipe takes, where a stack shows its count: white when the player has enough, red when not
            // (a single item shows none, as a stack of one doesn't)
            String text = compact(need);
            Gui.pushInFront(graphics);
            graphics.drawString(font, text, x + 17 - font.width(text), y + 9,
                available(ingredient) >= need ? 0xFFFFFFFF : 0xFFFF5555, true);
            Gui.pop(graphics);
        }
        return true;
    }

    /**
     * What a ghost cell shows: its ghost, or, when it stands for an ingredient of the selected recipe that several items
     * fit (a tag such as {@code #planks}), each of them in turn, a second each, as the recipe book shows them
     */
    private ItemStack shownGhost(Slot slot) {
        Optional<CountedIngredient> ingredient = ingredientOf(slot.index);
        if (ingredient.isPresent()) {
            List<ItemStack> items = Vanilla.items(ingredient.get().ingredient());
            if (items.size() > 1) {
                return items.get((int) (Util.getMillis() / 1000 % items.size()));
            }
        }
        return slot.getItem();
    }

    /** Where the screen draws, on the screen: the panel, and the book left of it when it shows (for recipe viewers) */
    public Rect2i shownArea() {
        return bookShown
            ? new Rect2i(leftPos, topPos, imageWidth, imageHeight)
            : new Rect2i(leftPos + PANEL_X, topPos, PANEL_WIDTH, PANEL_HEIGHT);
    }

    /** Where a cell of the grid is, on the screen (for recipe viewers dropping a ghost in it) */
    public Rect2i cellArea(int cell) {
        Slot slot = menu.slots.get(cell);
        return new Rect2i(leftPos + slot.x, topPos + slot.y, 16, 16);
    }

    /** "999", "9.9k", "100k", "2.1M": what fits on a cell; the tooltip has the exact count */
    public static String compact(long count) {
        if (count < 1_000) {
            return Long.toString(count);
        }
        if (count < 1_000_000) {
            return shorten(count / 1_000.0) + "k";
        }
        if (count < 1_000_000_000) {
            return shorten(count / 1_000_000.0) + "M";
        }
        return shorten(count / 1_000_000_000.0) + "G";
    }

    /** One decimal under 10, rounded down so that a count just short never reads as enough */
    private static String shorten(double value) {
        if (value >= 10) {
            return Long.toString((long) value);
        }
        String text = String.format(Locale.ROOT, "%.1f", Math.floor(value * 10) / 10);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    /** A raised panel in vanilla's grey */
    private static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFFFFFFF);
        graphics.fill(x + 2, y + 2, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, 0xFFC6C6C6);
    }

    /** A sunken box, as vanilla draws a slot: dark top and left edges, light bottom and right */
    private static void sunken(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + width, y + height, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF8B8B8B);
    }
}
