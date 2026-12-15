/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rei;

import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.client.ClientRecipes;
import com.alexguha.masterwork.client.Gui;
import com.alexguha.masterwork.client.MasterworkScreen;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * The table's recipes in REI, laid out as in JEI and EMI: the 3×3 grid, each ingredient in its cell of the recipe's
 * layout, an arrow and the result, then whether the player meets the requirements (as the server last told, drawn
 * each frame; listed on hover) and the experience cost. A count over one is drawn on its cell as the table's menu
 * draws it ("10k"), the exact count in the tooltip. Widgets are placed in screen space inside {@code bounds}; drawing
 * goes through lambdas whose graphics type is never named (REI 26.3 passes its own subclass).
 */
final class MasterworkReiCategory implements DisplayCategory<MasterworkReiDisplay> {
    private static final int PADDING = 5;
    private static final int GRID = 3 * 18;
    private static final int RESULT_X = 95;
    private static final int RESULT_Y = 19;
    private static final int STATUS_Y = GRID + 4;
    private static final int WIDTH = 118;
    private static final int HEIGHT = STATUS_Y + 9;

    /** Made when REI asks: our items exist only once the game has registered them */
    private final Renderer icon = EntryStacks.of(MasterworkBlocks.TABLE_ITEM.get());

    @Override
    public CategoryIdentifier<? extends MasterworkReiDisplay> getCategoryIdentifier() {
        return MasterworkReiPlugin.CATEGORY;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.masterwork.masterwork_table");
    }

    @Override
    public Renderer getIcon() {
        return icon;
    }

    @Override
    public int getDisplayWidth(MasterworkReiDisplay display) {
        return WIDTH + 2 * PADDING;
    }

    @Override
    public int getDisplayHeight() {
        return HEIGHT + 2 * PADDING;
    }

    @Override
    public List<Widget> setupDisplay(MasterworkReiDisplay display, Rectangle bounds) {
        MasterworkRecipe recipe = display.holder().value();
        int left = bounds.x + PADDING;
        int top = bounds.y + PADDING;
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        List<EntryIngredient> inputs = display.getInputEntries();
        for (int cell = 0; cell < 9; cell++) {
            int x = left + cell % 3 * 18 + 1;
            int y = top + cell / 3 * 18 + 1;
            int index = recipe.cells().indexOf(cell);
            if (index < 0) {
                widgets.add(Widgets.createSlot(new Point(x, y)).markInput());
                continue;
            }
            CountedIngredient ingredient = recipe.ingredients().get(index);
            List<Component> lines = new ArrayList<>();
            if (ingredient.count() > 1) {
                lines.add(Component.translatable("masterwork.jei.needs",
                    String.format(Locale.ROOT, "%,d", ingredient.count())).withStyle(ChatFormatting.GRAY));
            }
            if (index == recipe.copyIngredient()) {
                lines.add(Component.translatable("masterwork.menu.carries_over").withStyle(ChatFormatting.GRAY));
            }
            EntryIngredient entries = lines.isEmpty() ? inputs.get(index)
                : inputs.get(index).map(stack -> stack.copy().tooltip(lines));
            widgets.add(Widgets.createSlot(new Point(x, y)).entries(entries).markInput());
            if (ingredient.count() > 1) {
                String text = MasterworkScreen.compact(ingredient.count());
                widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
                    Font font = Minecraft.getInstance().font;
                    Gui.pushInFront(graphics);
                    graphics.drawString(font, text, x + 17 - font.width(text), y + 9, 0xFFFFFFFF, true);
                    Gui.pop(graphics);
                }));
            }
        }
        widgets.add(Widgets.createArrow(new Point(left + 60, top + 18)));
        widgets.add(Widgets.createResultSlotBackground(new Point(left + RESULT_X, top + RESULT_Y)));
        widgets.add(Widgets.createSlot(new Point(left + RESULT_X, top + RESULT_Y))
            .entries(display.getOutputEntries().get(0)).disableBackground().markOutput());

        int statusY = top + STATUS_Y;
        if (recipe.xpCost() > 0) {
            Component cost = Component.translatable(recipe.xpCost() == 1 ? "masterwork.menu.xp_cost.one"
                : "masterwork.menu.xp_cost", recipe.xpCost());
            widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
                Font font = Minecraft.getInstance().font;
                graphics.drawString(font, cost, left + WIDTH - font.width(cost), statusY, 0xFF80FF20, true);
            }));
        }
        RecipeView view = ClientRecipes.byId(Vanilla.id(display.holder())).orElse(null);
        if (view != null && !view.requirements().isEmpty()) {
            // locked or not as the server last told, which changes while REI is open: drawn and listed each frame
            widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
                boolean locked = ClientRecipes.locked(view.id());
                graphics.drawString(Minecraft.getInstance().font, Component.translatable(
                    locked ? "masterwork.jei.locked" : "masterwork.jei.unlocked")
                    .withStyle(locked ? ChatFormatting.RED : ChatFormatting.DARK_GREEN), left, statusY, 0xFFFFFFFF, false);
            }));
            Rectangle status = new Rectangle(left, statusY, 60, 9);
            widgets.add(Widgets.createTooltip(point -> status.contains(point) ? Tooltip.create(point, requirementLines(view))
                : null));
        }
        return widgets;
    }

    private static List<Component> requirementLines(RecipeView view) {
        boolean locked = ClientRecipes.locked(view.id());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(locked ? "masterwork.menu.requires" : "masterwork.menu.requirements_met")
            .withStyle(locked ? ChatFormatting.RED : ChatFormatting.GREEN));
        for (Component requirement : view.requirements()) {
            lines.add(Component.literal("  ").append(requirement).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
