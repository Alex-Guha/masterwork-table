/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Vanilla's {@code ImageButton} of 1.20.2, drawn from {@link WidgetSprites} (1.20.1's takes texture offsets) */
public class ImageButton extends Button {
    private final WidgetSprites sprites;

    public ImageButton(int x, int y, int width, int height, WidgetSprites sprites, OnPress onPress) {
        this(x, y, width, height, sprites, onPress, CommonComponents.EMPTY);
    }

    public ImageButton(int x, int y, int width, int height, WidgetSprites sprites, OnPress onPress, Component message) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.sprites = sprites;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        WidgetSprites.draw(graphics, sprites.get(isActive(), isHoveredOrFocused()), getX(), getY(), width, height);
    }
}
