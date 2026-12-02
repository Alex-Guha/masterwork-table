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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The table's screen, plain for the prototype: the recipe list on the left, the grid of ghosts with the Craft button in
 * the middle, the selected recipe on the right ("have / need" for each ingredient), the player's inventory below.
 */
public class MasterworkScreen extends AbstractContainerScreen<MasterworkMenu> {
    private static final int LIST_X = 8;
    private static final int LIST_Y = 18;
    private static final int LIST_WIDTH = 92;
    private static final int ROW_HEIGHT = 18;
    private static final int ROWS = 6;
    private static final int DETAILS_X = 168;
    private static final int DETAILS_Y = 18;
    private static final int DETAILS_WIDTH = 128;
    private static final int INGREDIENT_WIDTH = 64;
    private static final int TEXT = 0x404040;

    private Button craftButton;
    private Button clearButton;
    /** The first recipe shown in the list */
    private int scroll;

    public MasterworkScreen(MasterworkMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 304;
        imageHeight = 224;
        inventoryLabelX = MasterworkMenu.INVENTORY_X;
        inventoryLabelY = MasterworkMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        craftButton = addRenderableWidget(Button.builder(Component.translatable("masterwork.menu.craft"),
                button -> MasterworkTable.platform().sendToServer(new CraftRecipe(menu.containerId)))
            .bounds(leftPos + MasterworkMenu.GRID_X - 1, topPos + 78, 56, 20).build());
        clearButton = addRenderableWidget(Button.builder(Component.translatable("masterwork.menu.clear"),
                button -> select(Optional.empty()))
            .bounds(leftPos + MasterworkMenu.GRID_X - 1, topPos + 102, 56, 16).build());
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

    /** The recipes the ghosts placed so far could be part of (all of them with an empty grid), and the selected one */
    private List<RecipeView> listed() {
        List<ItemStack> ghosts = ghosts();
        Optional<ResourceLocation> selected = state().selected();
        return ClientRecipes.all().stream()
            .filter(recipe -> ghosts.isEmpty() || selected.equals(Optional.of(recipe.id()))
                || GridMatch.usesAll(ghosts, recipe.ingredients()))
            .toList();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        Optional<RecipeView> selected = selected();
        Component why = null;
        if (selected.isEmpty()) {
            why = Component.translatable("masterwork.menu.choose");
        } else if (locked(selected.get())) {
            why = Component.translatable("masterwork.menu.locked");
        } else if (!enough(selected.get())) {
            why = Component.translatable("masterwork.menu.not_enough");
        }
        craftButton.active = why == null;
        craftButton.setTooltip(why == null ? null : Tooltip.create(why));
        clearButton.active = selected.isPresent() || !ghosts().isEmpty();
        scroll = Math.max(0, Math.min(scroll, listed().size() - ROWS));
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
        panel(graphics, 0, 0, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            sunken(graphics, slot.x - 1, slot.y - 1, 18, 18);
        }
        renderList(graphics, mouseX - leftPos, mouseY - topPos);
        renderDetails(graphics);
        graphics.pose().popPose();
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        sunken(graphics, LIST_X - 1, LIST_Y - 1, LIST_WIDTH + 2, ROWS * ROW_HEIGHT + 2);
        List<RecipeView> recipes = listed();
        if (recipes.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("masterwork.menu.no_recipes"), LIST_X + 3, LIST_Y + 3,
                LIST_WIDTH - 6, 0xE0E0E0);
            return;
        }
        Optional<ResourceLocation> selected = state().selected();
        for (int row = 0; row < ROWS && scroll + row < recipes.size(); row++) {
            RecipeView recipe = recipes.get(scroll + row);
            int y = LIST_Y + row * ROW_HEIGHT;
            boolean hovered = mouseX >= LIST_X && mouseX < LIST_X + LIST_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT;
            if (selected.equals(Optional.of(recipe.id()))) {
                graphics.fill(LIST_X, y, LIST_X + LIST_WIDTH, y + ROW_HEIGHT, 0xFF5A6E9C);
            } else if (hovered) {
                graphics.fill(LIST_X, y, LIST_X + LIST_WIDTH, y + ROW_HEIGHT, 0xFFA0A0A0);
            }
            graphics.renderItem(recipe.result(), LIST_X + 1, y + 1);
            String name = font.plainSubstrByWidth(recipe.result().getHoverName().getString(), LIST_WIDTH - 22);
            graphics.drawString(font, name, LIST_X + 20, y + 5, locked(recipe) ? 0xFF9E9E9E : 0xFFFFFFFF);
            if (locked(recipe)) {
                // greyed: what the player works towards, shown but not yet craftable
                graphics.fill(LIST_X, y, LIST_X + 18, y + ROW_HEIGHT, 0x80303030);
            }
        }
    }

    private void renderDetails(GuiGraphics graphics) {
        Optional<RecipeView> selected = selected();
        if (selected.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("masterwork.menu.choose"), DETAILS_X, DETAILS_Y + 4,
                DETAILS_WIDTH, TEXT);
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

    /** The tooltip for the list, the status line or an ingredient under the mouse (relative to the panel) */
    private List<Component> tooltipAt(int x, int y) {
        List<Component> lines = new ArrayList<>();
        if (x >= LIST_X && x < LIST_X + LIST_WIDTH && y >= LIST_Y && y < LIST_Y + ROWS * ROW_HEIGHT) {
            int index = scroll + (y - LIST_Y) / ROW_HEIGHT;
            List<RecipeView> recipes = listed();
            if (index < recipes.size()) {
                RecipeView recipe = recipes.get(index);
                lines.add(recipe.result().getHoverName());
                requirementLines(recipe, lines);
            }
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
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        if (button == 0 && x >= LIST_X && x < LIST_X + LIST_WIDTH && y >= LIST_Y && y < LIST_Y + ROWS * ROW_HEIGHT) {
            int index = scroll + (y - LIST_Y) / ROW_HEIGHT;
            List<RecipeView> recipes = listed();
            if (index < recipes.size()) {
                ResourceLocation id = recipes.get(index).id();
                // clicking the selected recipe again deselects it and empties the grid
                select(state().selected().equals(Optional.of(id)) ? Optional.empty() : Optional.of(id));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        if (x >= LIST_X && x < LIST_X + LIST_WIDTH && y >= LIST_Y && y < LIST_Y + ROWS * ROW_HEIGHT) {
            scroll = Math.max(0, Math.min(scroll - (int) Math.signum(scrollY), listed().size() - ROWS));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
