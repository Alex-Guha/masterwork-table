/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rrv;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.client.ClientRecipes;
import com.alexguha.masterwork.client.Gui;
import com.alexguha.masterwork.client.MasterworkScreen;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.network.SelectRecipe;
import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.platform.Vanilla;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import cc.cassian.rrv.api.client.RecipeScreenContext;
import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewMenu;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewScreen;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * One table recipe in RRV, laid out as in JEI, EMI and REI: each ingredient in its cell of the recipe's layout in RRV's
 * crafting frame, the result, then the requirement status (as the server last told, drawn each frame; listed on hover)
 * and the experience cost. Cells hold single items (RRV would print a large count in vanilla's digits, over the next
 * cell, and may hand its stacks out): the count shows as the menu draws it through {@code RecipeViewScreenMixin}, the
 * exact count in the tooltip. The table's own "+" (RRV's would move items, with RRV on the server) selects the recipe
 * in the open table.
 */
public final class MasterworkRrvRecipe implements ReliableClientRecipe {
    /**
     * The count each cell's stacks stand for, by the stack itself: RRV puts the very stacks a recipe gives it into its
     * slots, and draws their counts through {@code RecipeViewScreenMixin}. Weak: RRV drops its recipes when it rebuilds
     */
    private static final Map<ItemStack, Integer> COUNTS = Collections.synchronizedMap(new WeakHashMap<>());

    private static final ResourceLocation FRAME = Ids.of("rrv", "textures/gui/type/crafting_bordered.png");

    private final RecipeHolder<MasterworkRecipe> holder;
    private final List<SlotContent> ingredients = new ArrayList<>();
    private final SlotContent result;

    MasterworkRrvRecipe(RecipeHolder<MasterworkRecipe> holder) {
        this.holder = holder;
        for (CountedIngredient ingredient : holder.value().ingredients()) {
            // our own single-item stacks of what the ingredient shows, so their count can be found by the stack
            List<ItemStack> stacks = SlotContent.of(ingredient.ingredient().display()).getValidContents().stream()
                .map(ItemStack::copy).toList();
            if (ingredient.count() > 1) {
                stacks.forEach(stack -> COUNTS.put(stack, ingredient.count()));
            }
            ingredients.add(SlotContent.of(stacks));
        }
        // a copy: RRV writes its own data into the result's stacks
        this.result = SlotContent.of(holder.value().resultStack().copy());
    }

    /** The text RRV draws as this stack's count, as the table's menu draws it ("10k"); null if the stack is none of ours */
    public static String countText(ItemStack stack) {
        Integer count = COUNTS.get(stack);
        return count == null ? null : MasterworkScreen.compact(count);
    }

    @Override
    public ReliableClientRecipeType getType() {
        return MasterworkRrvType.INSTANCE;
    }

    @Override
    public List<SlotContent> getIngredients() {
        return ingredients;
    }

    @Override
    public List<SlotContent> getResults() {
        return List.of(result);
    }

    @Override
    public ResourceLocation getId() {
        return Vanilla.id(holder);
    }

    /** RRV's craftables panel counts the player's inventory, not the storage the table draws from: kept out of it */
    @Override
    public boolean isVisualOnly() {
        return true;
    }

    /** The cell's ingredient, or nothing */
    private SlotContent cell(int cell) {
        int index = holder.value().cells().indexOf(cell);
        return index < 0 ? SlotContent.of() : ingredients.get(index);
    }

    /** The lines a cell's stack adds to its tooltip: the exact count, and whether its item carries over */
    private RecipeViewMenu.AdditionalStackModifier lines(int cell) {
        MasterworkRecipe recipe = holder.value();
        int index = recipe.cells().indexOf(cell);
        if (index < 0) {
            return RecipeViewMenu.AdditionalStackModifier.NONE;
        }
        CountedIngredient ingredient = recipe.ingredients().get(index);
        boolean carries = index == recipe.copyIngredient();
        return (stack, tooltip) -> {
            if (ingredient.count() > 1) {
                tooltip.add(Component.translatable("masterwork.jei.needs",
                    String.format(Locale.ROOT, "%,d", ingredient.count())).withStyle(ChatFormatting.GRAY));
            }
            if (carries) {
                tooltip.add(Component.translatable("masterwork.menu.carries_over").withStyle(ChatFormatting.GRAY));
            }
        };
    }

    //? if >=26.4 {
    /*@Override
    public void addSlots(cc.cassian.rrv.api.recipe.SlotPlacementDefinition slots) {
        for (int cell = 0; cell < MasterworkRrvType.RESULT; cell++) {
            slots.addItemSlot(cell(cell), MasterworkRrvType.cellX(cell), MasterworkRrvType.cellY(cell))
                .addAdditionalStackModifier(lines(cell));
        }
        slots.addItemSlot(result, MasterworkRrvType.RESULT_X, MasterworkRrvType.RESULT_Y);
    }
    *///?} else {
    public void bindSlots(RecipeViewMenu.SlotFillContext slots) {
        for (int cell = 0; cell < MasterworkRrvType.RESULT; cell++) {
            slots.bindSlot(cell, cell(cell));
            slots.addAdditionalStackModifier(cell, lines(cell));
        }
        slots.bindSlot(MasterworkRrvType.RESULT, result);
    }
    //?}

    @Override
    public void renderRecipe(RecipeScreenContext context) {
        Font font = context.font();
        GuiGraphics graphics = context.guiGraphics();
        Gui.blit(graphics, FRAME, 0, 0, 0, 0, MasterworkRrvType.WIDTH, MasterworkRrvType.FRAME_HEIGHT,
            MasterworkRrvType.WIDTH, MasterworkRrvType.FRAME_HEIGHT);
        MasterworkRecipe recipe = holder.value();
        if (recipe.xpCost() > 0) {
            Component cost = Component.translatable(recipe.xpCost() == 1 ? "masterwork.menu.xp_cost.one"
                : "masterwork.menu.xp_cost", recipe.xpCost());
            graphics.drawString(font, cost, MasterworkRrvType.WIDTH - font.width(cost),
                MasterworkRrvType.STATUS_Y, 0xFF80FF20, true);
        }
        RecipeView view = ClientRecipes.byId(Vanilla.id(holder)).orElse(null);
        if (view == null || view.requirements().isEmpty()) {
            return;
        }
        // locked or not as the server last told, which changes while RRV is open: drawn each frame
        boolean locked = ClientRecipes.locked(view.id());
        Component status = Component.translatable(locked ? "masterwork.jei.locked" : "masterwork.jei.unlocked")
            .withStyle(locked ? ChatFormatting.RED : ChatFormatting.DARK_GREEN);
        graphics.drawString(font, status, 0, MasterworkRrvType.STATUS_Y, 0xFFFFFFFF, false);
        if (context.mouseX() >= 0 && context.mouseX() < font.width(status)
                && context.mouseY() >= MasterworkRrvType.STATUS_Y && context.mouseY() < MasterworkRrvType.STATUS_Y + 9) {
            Gui.tooltip(graphics, font, requirementLines(view, locked), context.absoluteMouseX(),
                context.absoluteMouseY());
        }
    }

    private static List<Component> requirementLines(RecipeView view, boolean locked) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(locked ? "masterwork.menu.requires" : "masterwork.menu.requirements_met")
            .withStyle(locked ? ChatFormatting.RED : ChatFormatting.GREEN));
        for (Component requirement : view.requirements()) {
            lines.add(Component.literal("  ").append(requirement).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    /**
     * Opened from the table's screen: our "+" where RRV puts its own, selecting the recipe in the open table, as the
     * book does, locked or short of items, and going back to the table
     */
    @Override
    public void addRecipeWidgets(RecipeScreenContext context) {
        if (!(context.screen() instanceof RecipeViewScreen view)
                || !(view.getMenu().getParentScreen() instanceof MasterworkScreen table)) {
            return;
        }
        ReliableClientRecipe.RecipePosition position = context.recipePosition();
        Button select = Button.builder(Component.literal("+"), button -> {
            MasterworkTable.platform().sendToServer(
                new SelectRecipe(table.getMenu().containerId, Optional.of(Vanilla.id(holder))));
            //? if >=26.1 {
            /*Minecraft.getInstance().gui.setScreen(table);
            *///?} else {
            Minecraft.getInstance().setScreen(table);
            //?}
        }).bounds(position.left() + position.width() + 4, position.top() + position.height() / 2 - 20, 12, 12).build();
        select.setTooltip(Tooltip.create(Component.translatable("masterwork.viewer.select")));
        context.widgets().addRecipeWidget(select);
    }
}
