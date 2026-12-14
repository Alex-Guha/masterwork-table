/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.jei;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.client.ClientRecipes;
import com.alexguha.masterwork.client.MasterworkScreen;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.recipe.CountedIngredient;
import com.alexguha.masterwork.recipe.MasterworkRecipe;
import com.alexguha.masterwork.client.Gui;
import com.alexguha.masterwork.platform.Vanilla;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * The table's recipes in JEI: the ingredients in a 3×3 grid, each in its cell of the recipe's layout as the book does, an arrow
 * and the result. A count over one is drawn on its cell as the table's menu draws it ("10k"), the exact count in the
 * tooltip; the slots hold single items, as an item stack can't say 10,000. A recipe with requirements says under the
 * grid whether the player meets them, as the server last told ({@link ClientRecipes#locked}), and lists them on hover.
 * A recipe that spends experience says how many levels at the right of that line.
 */
public class MasterworkCategory implements IRecipeCategory<RecipeHolder<MasterworkRecipe>> {
    //? if >=1.21 {
    public static final RecipeType<RecipeHolder<MasterworkRecipe>> TYPE =
        RecipeType.createRecipeHolderType(Ids.of(MasterworkTable.MODID, "crafting"));
    //?} else {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    public static final RecipeType<RecipeHolder<MasterworkRecipe>> TYPE =
        new RecipeType<>(Ids.of(MasterworkTable.MODID, "crafting"), (Class) RecipeHolder.class);
    *///?}

    private static final int GRID = 3 * 18;
    private static final int RESULT_X = 95;
    private static final int RESULT_Y = 19;
    private static final int STATUS_Y = GRID + 4;
    private static final int WIDTH = 118;
    private static final int HEIGHT = STATUS_Y + 9;

    private final IDrawable icon;
    /** Drawn by hand: JEI's arrow widget ({@code addRecipeArrowWidget}) is missing before JEI 19.51 */
    private final IDrawable arrow;

    public MasterworkCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableItemStack(new ItemStack(MasterworkBlocks.TABLE_ITEM.get()));
        arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public RecipeType<RecipeHolder<MasterworkRecipe>> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.masterwork.masterwork_table");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MasterworkRecipe> recipe, IFocusGroup focuses) {
        List<CountedIngredient> ingredients = recipe.value().ingredients();
        List<Integer> cells = recipe.value().cells();
        for (int cell = 0; cell < 9; cell++) {
            IRecipeSlotBuilder slot = builder.addInputSlot(cell % 3 * 18 + 1, cell / 3 * 18 + 1).setStandardSlotBackground();
            int index = cells.indexOf(cell);
            if (index >= 0) {
                CountedIngredient ingredient = ingredients.get(index);
                slot.addIngredients(ingredient.ingredient());
                if (index == recipe.value().copyIngredient()) {
                    slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("masterwork.menu.carries_over").withStyle(ChatFormatting.GRAY)));
                }
                if (ingredient.count() > 1) {
                    long count = ingredient.count();
                    slot.setOverlay(new Count(count), 0, 0);
                    slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("masterwork.jei.needs",
                        String.format(Locale.ROOT, "%,d", count)).withStyle(ChatFormatting.GRAY)));
                }
            }
        }
        builder.addOutputSlot(RESULT_X, RESULT_Y).setOutputSlotBackground().addItemStack(recipe.value().resultStack());
        builder.setShapeless();
    }

    @Override
    public void draw(RecipeHolder<MasterworkRecipe> recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                     double mouseY) {
        arrow.draw(graphics, GRID + 7, RESULT_Y);
        Font font = Minecraft.getInstance().font;
        int cost = recipe.value().xpCost();
        if (cost > 0) {
            // the levels the craft spends, at the right under the result, in the anvil's green
            Component text = Component.translatable(cost == 1 ? "masterwork.menu.xp_cost.one" : "masterwork.menu.xp_cost", cost);
            graphics.drawString(font, text, WIDTH - font.width(text), STATUS_Y, 0xFF80FF20, true);
        }
        RecipeView view = ClientRecipes.byId(Vanilla.id(recipe)).orElse(null);
        if (view == null || view.requirements().isEmpty()) {
            return;
        }
        boolean locked = ClientRecipes.locked(Vanilla.id(recipe));
        Component status = Component.translatable(locked ? "masterwork.jei.locked" : "masterwork.jei.unlocked")
            .withStyle(locked ? ChatFormatting.RED : ChatFormatting.DARK_GREEN);
        graphics.drawString(font, status, 0, STATUS_Y, 0xFFFFFFFF, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<MasterworkRecipe> recipe, IRecipeSlotsView slots,
                           double mouseX, double mouseY) {
        RecipeView view = ClientRecipes.byId(Vanilla.id(recipe)).orElse(null);
        if (view == null || view.requirements().isEmpty() || mouseY < STATUS_Y || mouseY >= HEIGHT) {
            return;
        }
        boolean locked = ClientRecipes.locked(Vanilla.id(recipe));
        tooltip.add(Component.translatable(locked ? "masterwork.menu.requires" : "masterwork.menu.requirements_met")
            .withStyle(locked ? ChatFormatting.RED : ChatFormatting.GREEN));
        for (Component requirement : view.requirements()) {
            tooltip.add(Component.literal("  ").append(requirement).withStyle(ChatFormatting.GRAY));
        }
    }

    /** An ingredient's count on its slot, where a stack's would be, as the table's menu draws it */
    private record Count(long count) implements IDrawable {
        @Override
        public int getWidth() {
            return 16;
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public void draw(GuiGraphics graphics, int x, int y) {
            Font font = Minecraft.getInstance().font;
            String text = MasterworkScreen.compact(count);
            Gui.pushInFront(graphics);
            graphics.drawString(font, text, x + 17 - font.width(text), y + 9, 0xFFFFFFFF, true);
            Gui.pop(graphics);
        }
    }
}
