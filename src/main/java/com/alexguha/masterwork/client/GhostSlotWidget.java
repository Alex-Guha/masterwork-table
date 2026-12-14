/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A cell of the table's grid from 26.4, when each slot draws itself: its ghost, faded, with what the recipe takes
 * ({@link MasterworkScreen#drawGhost}), and the ghost's tooltip ({@link MasterworkScreen#ghostTooltip})
 */
final class GhostSlotWidget extends SlotWidget {
    private final MasterworkScreen screen;

    GhostSlotWidget(MasterworkScreen screen, Slot slot, Minecraft minecraft, int containerWidth, int leftPos, int topPos) {
        super(slot, minecraft, containerWidth, leftPos, topPos, new SlotWidget.TooltipProvider() {
            @Override
            public Tooltip forFilledSlot(Slot filled, ItemStack contents) {
                return Tooltip.create(CommonComponents.joinLines(screen.ghostTooltip(filled)));
            }
        });
        this.screen = screen;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphics graphics) {
        if (slot().isActive() && slot().hasItem()) {
            extractSlotHighlight(graphics, SLOT_HIGHLIGHT_BACK_SPRITE);
            screen.drawGhost(graphics, slot(), getX() + 1, getY() + 1);
            extractSlotHighlight(graphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
        } else {
            super.extractWidgetRenderState(graphics);
        }
    }
}
