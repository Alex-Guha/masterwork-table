/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.emi;

import com.alexguha.masterwork.client.ClientRecipes;
import com.alexguha.masterwork.client.MasterworkScreen;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.platform.Vanilla;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * One table recipe in EMI, laid out as in JEI: the 3×3 grid, each ingredient in its cell, an arrow and the result, then
 * the requirement status and the experience cost underneath. The inputs carry their real amounts, so EMI's recipe tree
 * adds them up; the slots draw a count over one as the table's menu does ("10k"), the exact count in the tooltip.
 */
final class MasterworkEmiRecipe extends BasicEmiRecipe {
    private static final int RESULT_X = 82;
    private static final int RESULT_Y = 14;
    private static final int STATUS_Y = 3 * 18 + 4;
    private static final int WIDTH = 118;
    private static final int HEIGHT = STATUS_Y + 9;

    private final RecipeHolder<MasterworkRecipe> holder;

    MasterworkEmiRecipe(RecipeHolder<MasterworkRecipe> holder) {
        super(MasterworkEmiPlugin.CATEGORY, Vanilla.id(holder), WIDTH, HEIGHT);
        this.holder = holder;
        for (CountedIngredient ingredient : holder.value().ingredients()) {
            inputs.add(EmiIngredient.of(ingredient.ingredient(), ingredient.count()));
        }
        outputs.add(EmiStack.of(holder.value().resultStack()));
    }

    //? if >=1.21 {
    @Override
    public RecipeHolder<?> getBackingRecipe() {
        return holder;
    }
    //?} else {
    /*@Override
    public net.minecraft.world.item.crafting.Recipe<?> getBackingRecipe() {
        return holder.value();
    }
    *///?}

    @Override
    public void addWidgets(WidgetHolder widgets) {
        MasterworkRecipe recipe = holder.value();
        for (int cell = 0; cell < 9; cell++) {
            int index = recipe.cells().indexOf(cell);
            int x = cell % 3 * 18;
            int y = cell / 3 * 18;
            if (index < 0) {
                widgets.addSlot(EmiStack.EMPTY, x, y);
                continue;
            }
            CountedIngredient ingredient = recipe.ingredients().get(index);
            SlotWidget slot = widgets.add(new CountSlot(inputs.get(index), x, y, ingredient.count()));
            if (ingredient.count() > 1) {
                slot.appendTooltip(Component.translatable("masterwork.jei.needs",
                    String.format(Locale.ROOT, "%,d", ingredient.count())).withStyle(ChatFormatting.GRAY));
            }
            if (index == recipe.copyIngredient()) {
                slot.appendTooltip(Component.translatable("masterwork.menu.carries_over").withStyle(ChatFormatting.GRAY));
            }
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 56, 18);
        widgets.addSlot(outputs.get(0), RESULT_X, RESULT_Y).large(true).recipeContext(this);
        if (recipe.xpCost() > 0) {
            Component cost = Component.translatable(recipe.xpCost() == 1 ? "masterwork.menu.xp_cost.one" : "masterwork.menu.xp_cost",
                recipe.xpCost());
            widgets.addText(cost, WIDTH - Minecraft.getInstance().font.width(cost), STATUS_Y, 0x80FF20, true);
        }
        RecipeView view = ClientRecipes.byId(Vanilla.id(holder)).orElse(null);
        if (view != null && !view.requirements().isEmpty()) {
            // locked or not as the server last told, which changes while EMI is open: drawn each frame
            widgets.addDrawable(0, STATUS_Y, 60, 9, (graphics, mouseX, mouseY, delta) -> {
                boolean locked = ClientRecipes.locked(Vanilla.id(holder));
                graphics.drawString(Minecraft.getInstance().font, Component.translatable(
                    locked ? "masterwork.jei.locked" : "masterwork.jei.unlocked")
                    .withStyle(locked ? ChatFormatting.RED : ChatFormatting.DARK_GREEN), 0, 0, 0xFFFFFF, false);
            });
            widgets.addTooltipText(requirementLines(view), 0, STATUS_Y, 60, 9);
        }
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

    /** A slot drawing its count as the table's menu does, where EMI would print "10,000" across the next slot */
    private static final class CountSlot extends SlotWidget {
        private final long count;

        CountSlot(EmiIngredient stack, int x, int y, long count) {
            super(stack, x, y);
            this.count = count;
        }

        @Override
        public void drawStack(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            int x = getBounds().x() + 1;
            int y = getBounds().y() + 1;
            getStack().render(graphics, x, y, delta, EmiIngredient.RENDER_ICON);
            if (count > 1) {
                Font font = Minecraft.getInstance().font;
                String text = MasterworkScreen.compact(count);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.drawString(font, text, x + 17 - font.width(text), y + 9, 0xFFFFFF, true);
                graphics.pose().popPose();
            }
        }
    }
}
