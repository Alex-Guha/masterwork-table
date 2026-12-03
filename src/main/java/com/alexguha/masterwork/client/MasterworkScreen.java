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
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.GridMatch;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The table's screen. On the left, behind vanilla's green book button, a recipe book in vanilla's style: a search box, a toggle for craftable recipes only,
 * and pages of tiles, green when the player can craft the recipe now and red when not. On the right the table's panel:
 * the grid of ghosts with the Craft button, the selected recipe ("have / need" for each ingredient), and the player's
 * inventory. The book's art is vanilla's own, read from the game's resources.
 */
public class MasterworkScreen extends AbstractContainerScreen<MasterworkMenu> {
    private static final ResourceLocation BOOK = ResourceLocation.withDefaultNamespace("textures/gui/recipe_book.png");
    private static final int BOOK_WIDTH = 147;
    private static final int BOOK_HEIGHT = 166;
    private static final ResourceLocation TILE_CRAFTABLE = ResourceLocation.withDefaultNamespace("recipe_book/slot_craftable");
    private static final ResourceLocation TILE_UNCRAFTABLE = ResourceLocation.withDefaultNamespace("recipe_book/slot_uncraftable");
    private static final WidgetSprites FILTER_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("recipe_book/filter_enabled"),
        ResourceLocation.withDefaultNamespace("recipe_book/filter_disabled"),
        ResourceLocation.withDefaultNamespace("recipe_book/filter_enabled_highlighted"),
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
    private static final int PANEL_WIDTH = 248;
    private static final int DETAILS_X = PANEL_X + 114;
    /** The Craft and Clear buttons, stacked right of the grid, the size of vanilla's book button */
    private static final int ACTIONS_X = MasterworkMenu.GRID_X + 3 * 18 + 3;
    private static final WidgetSprites CRAFT_SPRITES = new WidgetSprites(
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/craft"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/craft_disabled"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/craft_highlighted"));
    private static final WidgetSprites CLEAR_SPRITES = new WidgetSprites(
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/clear"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/clear_disabled"),
        ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "button/clear_highlighted"));
    private static final int DETAILS_Y = 18;
    private static final int DETAILS_WIDTH = 126;
    private static final int INGREDIENT_WIDTH = 63;
    private static final int TEXT = 0x404040;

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
    private StateSwitchingButton filterButton;
    private StateSwitchingButton forwardButton;
    private StateSwitchingButton backButton;
    private int page;

    public MasterworkScreen(MasterworkMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = PANEL_X + PANEL_WIDTH;
        imageHeight = 222;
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
        bookButton = addRenderableWidget(new ImageButton(0, 0, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, button -> {
            bookOpen = !bookOpen;
            rebuildWidgets();
        }));
        bookShown = bookOpen && bookButton.visible && children().contains(bookButton);
        leftPos = bookShown ? (width - imageWidth) / 2 : (width - PANEL_WIDTH) / 2 - PANEL_X;
        bookButton.setPosition(leftPos + PANEL_X + 5, topPos + 35);
        craftButton = addRenderableWidget(new ImageButton(leftPos + ACTIONS_X, topPos + MasterworkMenu.GRID_Y + 7, 20, 18,
            CRAFT_SPRITES, button -> MasterworkTable.platform().sendToServer(new CraftRecipe(menu.containerId)),
            Component.translatable("masterwork.menu.craft")));
        clearButton = addRenderableWidget(new ImageButton(leftPos + ACTIONS_X, topPos + MasterworkMenu.GRID_Y + 29, 20, 18,
            CLEAR_SPRITES, button -> select(Optional.empty()), Component.translatable("masterwork.menu.clear")));
        clearButton.setTooltip(Tooltip.create(Component.translatable("masterwork.menu.clear")));

        if (bookShown) {
            initBook(search);
        }
    }

    private void initBook(String search) {
        searchBox = addRenderableWidget(new EditBox(font, leftPos + 25, topPos + 13, 81, font.lineHeight + 5,
            Component.translatable("itemGroup.search")));
        searchBox.setMaxLength(50);
        searchBox.setTextColor(0xFFFFFF);
        searchBox.setValue(search);
        searchBox.setHint(Component.translatable("gui.recipebook.search_hint")
            .withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
        searchBox.setResponder(text -> page = 0);

        filterButton = addRenderableWidget(new StateSwitchingButton(leftPos + 110, topPos + 12, 26, 16, craftableOnly) {
            @Override
            public void onClick(double mouseX, double mouseY) {
                craftableOnly = !craftableOnly;
                setStateTriggered(craftableOnly);
                page = 0;
                updateFilterTooltip();
            }
        });
        filterButton.initTextureValues(FILTER_SPRITES);
        updateFilterTooltip();

        forwardButton = addRenderableWidget(new StateSwitchingButton(leftPos + 93, topPos + 137, 12, 17, false) {
            @Override
            public void onClick(double mouseX, double mouseY) {
                page++;
            }
        });
        forwardButton.initTextureValues(PAGE_FORWARD_SPRITES);
        backButton = addRenderableWidget(new StateSwitchingButton(leftPos + 38, topPos + 137, 12, 17, true) {
            @Override
            public void onClick(double mouseX, double mouseY) {
                page--;
            }
        });
        backButton.initTextureValues(PAGE_BACKWARD_SPRITES);
        updatePages();
    }

    /** Keeps the page within the book and shows the arrows that lead somewhere: at once when the book opens, then each tick */
    private void updatePages() {
        int pages = pages(listed());
        page = Math.max(0, Math.min(page, pages - 1));
        forwardButton.visible = pages > 1 && page < pages - 1;
        backButton.visible = pages > 1 && page > 0;
    }

    private void updateFilterTooltip() {
        filterButton.setTooltip(Tooltip.create(Component.translatable(
            craftableOnly ? "gui.recipebook.toggleRecipes.craftable" : "gui.recipebook.toggleRecipes.all")));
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
     * The book's recipes: those the ghosts placed so far could be part of (all of them with an empty grid) whose name
     * has the search text, craftable ones only when the toggle is on; the selected recipe always
     */
    private List<RecipeView> listed() {
        List<ItemStack> ghosts = ghosts();
        Optional<ResourceLocation> selected = state().selected();
        String search = search();
        return ClientRecipes.all().stream()
            .filter(recipe -> selected.equals(Optional.of(recipe.id()))
                || (ghosts.isEmpty() || GridMatch.usesAll(ghosts, recipe.ingredients()))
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
        Optional<RecipeView> selected = selected();
        Component why = null;
        if (selected.isEmpty()) {
            why = Component.empty();
        } else if (locked(selected.get())) {
            why = Component.translatable("masterwork.menu.locked");
        } else if (!enough(selected.get())) {
            why = Component.translatable("masterwork.menu.not_enough");
        }
        craftButton.active = why == null;
        MutableComponent craftTooltip = Component.translatable("masterwork.menu.craft");
        if (why != null && !why.getString().isEmpty()) {
            craftTooltip.append("\n").append(why.copy().withStyle(ChatFormatting.GRAY));
        }
        craftButton.setTooltip(Tooltip.create(craftTooltip));
        clearButton.active = selected.isPresent() || !ghosts().isEmpty();
        if (bookShown) {
            updatePages();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        List<Component> tooltip = tooltipAt(mouseX - leftPos, mouseY - topPos);
        if (!tooltip.isEmpty()) {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        panel(graphics, PANEL_X, 0, PANEL_WIDTH, imageHeight);
        for (Slot slot : menu.slots) {
            sunken(graphics, slot.x - 1, slot.y - 1, 18, 18);
        }
        if (bookShown) {
            graphics.blit(BOOK, 0, 0, 1, 1, BOOK_WIDTH, BOOK_HEIGHT);
            renderBook(graphics, mouseX - leftPos, mouseY - topPos);
        }
        renderDetails(graphics);
        graphics.pose().popPose();
    }

    private void renderBook(GuiGraphics graphics, int mouseX, int mouseY) {
        List<RecipeView> recipes = listed();
        if (recipes.isEmpty()) {
            if (!ghosts().isEmpty()) {
                graphics.drawWordWrap(font, Component.translatable("masterwork.menu.no_recipes"), TILES_X + 2,
                    TILES_Y + 4, COLUMNS * TILE - 4, 0xE0E0E0);
            }
            return;
        }
        Optional<ResourceLocation> selected = state().selected();
        for (int i = 0; i < TILES_PER_PAGE && page * TILES_PER_PAGE + i < recipes.size(); i++) {
            RecipeView recipe = recipes.get(page * TILES_PER_PAGE + i);
            int x = TILES_X + i % COLUMNS * TILE;
            int y = TILES_Y + i / COLUMNS * TILE;
            graphics.blitSprite(craftable(recipe) ? TILE_CRAFTABLE : TILE_UNCRAFTABLE, x, y, TILE, TILE);
            graphics.renderItem(recipe.result(), x + 4, y + 4);
            if (locked(recipe)) {
                // greyed: what the player works towards, shown but not yet theirs to craft
                graphics.fill(RenderType.guiOverlay(), x + 1, y + 1, x + TILE - 1, y + TILE - 1, 0xA0303030);
            }
            if (selected.equals(Optional.of(recipe.id()))) {
                graphics.renderOutline(x, y, TILE, TILE, 0xFFFFFFFF);
            } else if (mouseX >= x && mouseX < x + TILE && mouseY >= y && mouseY < y + TILE) {
                graphics.fill(RenderType.guiOverlay(), x + 1, y + 1, x + TILE - 1, y + TILE - 1, 0x40FFFFFF);
            }
        }
        int pages = pages(recipes);
        if (pages > 1) {
            String text = (page + 1) + "/" + pages;
            graphics.drawString(font, text, 73 - font.width(text) / 2, 141, 0xFFFFFFFF, false);
        }
    }

    private void renderDetails(GuiGraphics graphics) {
        Optional<RecipeView> selected = selected();
        if (selected.isEmpty()) {
            return;
        }
        RecipeView recipe = selected.get();
        graphics.renderItem(recipe.result(), DETAILS_X, DETAILS_Y);
        graphics.renderItemDecorations(font, recipe.result(), DETAILS_X, DETAILS_Y);
        String name = font.plainSubstrByWidth(recipe.result().getHoverName().getString(), DETAILS_WIDTH - 20);
        graphics.drawString(font, name, DETAILS_X + 20, DETAILS_Y, TEXT, false);
        graphics.drawString(font, status(recipe), DETAILS_X + 20, DETAILS_Y + 9, 0xFFFFFFFF, false);
        List<Long> available = state().available();
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            int x = DETAILS_X + i % 2 * INGREDIENT_WIDTH;
            int y = DETAILS_Y + 20 + i / 2 * 18;
            CountedIngredient ingredient = recipe.ingredients().get(i);
            graphics.renderItem(shownItem(ingredient), x, y);
            long have = i < available.size() ? available.get(i) : 0;
            String counts = compact(have) + "/" + compact(ingredient.count());
            graphics.drawString(font, counts, x + 18, y + 5, have >= ingredient.count() ? 0xFF2E7D32 : 0xFFB71C1C, false);
        }
    }

    private Component status(RecipeView recipe) {
        if (locked(recipe)) {
            return Component.translatable("masterwork.menu.locked").withStyle(ChatFormatting.DARK_RED);
        }
        if (!enough(recipe)) {
            return Component.translatable("masterwork.menu.missing").withStyle(ChatFormatting.DARK_RED);
        }
        return Component.translatable("masterwork.menu.ready").withStyle(ChatFormatting.DARK_GREEN);
    }

    /** One of the ingredient's items, a new one each second: a tag shows its items in turn */
    private static ItemStack shownItem(CountedIngredient ingredient) {
        ItemStack[] items = ingredient.ingredient().getItems();
        if (items.length == 0) {
            return ItemStack.EMPTY;
        }
        return items[(int) (Util.getMillis() / 1000 % items.length)];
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

    /** The tooltip for the book, the selected recipe or an ingredient under the mouse (relative to the screen's corner) */
    private List<Component> tooltipAt(int x, int y) {
        List<Component> lines = new ArrayList<>();
        Optional<RecipeView> tile = tileAt(x, y);
        if (tile.isPresent()) {
            lines.add(tile.get().result().getHoverName());
            requirementLines(tile.get(), lines);
            return lines;
        }
        Optional<RecipeView> selected = selected();
        if (selected.isEmpty()) {
            return lines;
        }
        RecipeView recipe = selected.get();
        if (x >= DETAILS_X && x < DETAILS_X + DETAILS_WIDTH && y >= DETAILS_Y && y < DETAILS_Y + 18) {
            lines.add(recipe.result().getHoverName());
            requirementLines(recipe, lines);
            return lines;
        }
        for (int i = 0; i < recipe.ingredients().size(); i++) {
            int ingredientX = DETAILS_X + i % 2 * INGREDIENT_WIDTH;
            int ingredientY = DETAILS_Y + 20 + i / 2 * 18;
            if (x >= ingredientX && x < ingredientX + INGREDIENT_WIDTH && y >= ingredientY && y < ingredientY + 18) {
                CountedIngredient ingredient = recipe.ingredients().get(i);
                lines.add(shownItem(ingredient).getHoverName());
                List<Long> available = state().available();
                long have = i < available.size() ? available.get(i) : 0;
                lines.add(Component.translatable("masterwork.menu.have_need",
                    String.format(Locale.ROOT, "%,d", have), String.format(Locale.ROOT, "%,d", ingredient.count()))
                    .withStyle(have >= ingredient.count() ? ChatFormatting.GREEN : ChatFormatting.RED));
                return lines;
            }
        }
        return lines;
    }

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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (searchBox != null && !searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setFocused(false);
        }
        Optional<RecipeView> tile = tileAt((int) mouseX - leftPos, (int) mouseY - topPos);
        if (button == 0 && tile.isPresent()) {
            ResourceLocation id = tile.get().id();
            // clicking the selected recipe again deselects it and empties the grid
            select(state().selected().equals(Optional.of(id)) ? Optional.empty() : Optional.of(id));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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

    /** While the search box has the focus, every key but Escape is the box's: E types an e rather than closing */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** With the book closed, its place left of the panel is outside: a click there drops what the cursor holds */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        int start = left + (bookShown ? 0 : PANEL_X);
        return mouseX < start || mouseY < top || mouseX >= left + imageWidth || mouseY >= top + imageHeight;
    }

    /** A ghost is drawn faded, like the recipe book's: an item the table will draw, not one in it */
    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof MasterworkMenu.GhostSlot && slot.hasItem()) {
            graphics.renderFakeItem(slot.getItem(), slot.x, slot.y);
            graphics.fill(RenderType.guiGhostRecipeOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, 0x60FFFFFF);
            return;
        }
        super.renderSlot(graphics, slot);
    }

    /** "999", "9.9k", "100k", "2.1M": what fits beside an ingredient; the tooltip has the exact count */
    static String compact(long count) {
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
