/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rrv;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.platform.Ids;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The table's category in RRV: its size (RRV's crafting frame, a line under it for the requirements and the cost),
 * and the table as the workstation, which also makes the table's uses list every recipe of ours. Before RRV 9's 26.4
 * build the slots' places are the type's ({@link #placeSlots}); from then on each recipe places its own.
 */
final class MasterworkRrvType implements ReliableClientRecipeType {
    static final MasterworkRrvType INSTANCE = new MasterworkRrvType();
    static final int WIDTH = 122;
    static final int FRAME_HEIGHT = 60;
    static final int STATUS_Y = FRAME_HEIGHT + 3;
    static final int HEIGHT = STATUS_Y + 9;
    /** The result's slot, after the nine cells */
    static final int RESULT = 9;

    private MasterworkRrvType() {
    }

    /** Where a cell's slot sits in RRV's crafting frame */
    static int cellX(int cell) {
        return 4 + cell % 3 * 18;
    }

    static int cellY(int cell) {
        return 4 + cell / 3 * 18;
    }

    static final int RESULT_X = 98;
    static final int RESULT_Y = 22;

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.masterwork.masterwork_table");
    }

    @Override
    public int getDisplayWidth() {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return HEIGHT;
    }

    /** None: RRV would stretch it over the whole display; the recipe draws the frame ({@link MasterworkRrvRecipe}) */
    @Override
    public ResourceLocation getGuiTexture() {
        return null;
    }

    @Override
    public ResourceLocation getId() {
        return Ids.of(MasterworkTable.MODID, "crafting");
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(MasterworkBlocks.TABLE_ITEM.get());
    }

    @Override
    public List<ItemStack> getCraftReferences() {
        return List.of(getIcon());
    }

    //? if <26.4 {
    public int getSlotCount() {
        return RESULT + 1;
    }

    public void placeSlots(cc.cassian.rrv.common.recipe.inventory.RecipeViewMenu.SlotDefinition slots) {
        for (int cell = 0; cell < RESULT; cell++) {
            slots.addItemSlot(cell, cellX(cell), cellY(cell));
        }
        slots.addItemSlot(RESULT, RESULT_X, RESULT_Y);
    }
    //?}
}
