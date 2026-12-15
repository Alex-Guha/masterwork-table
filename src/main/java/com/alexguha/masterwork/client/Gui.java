/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.11 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?} else {
import net.minecraft.client.renderer.RenderType;
//?}

/**
 * The GUI drawing calls whose shape changed between the Minecraft versions we build for (1.21.6 drew the GUI anew:
 * pipelines, a 2D pose stack, tooltips drawn after the frame), each behind one method, as {@code platform.Vanilla} does
 * for the rest
 */
public final class Gui {
    private Gui() {
    }

    /** Part of a 256×256 texture, at {@code (u, v)}, drawn at {@code (x, y)} */
    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int u, int v, int width,
                            int height) {
        //? if >=1.21.11 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, 256, 256);
        *///?} else {
        graphics.blit(texture, x, y, u, v, width, height);
        //?}
    }

    /** Part of a texture of any size ({@code textureWidth} × {@code textureHeight}), at {@code (u, v)}, drawn at {@code (x, y)} */
    public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int u, int v, int width,
                            int height, int textureWidth, int textureHeight) {
        //? if >=1.21.11 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
        *///?} else {
        graphics.blit(texture, x, y, u, v, width, height, textureWidth, textureHeight);
        //?}
    }

    /** A sprite of the GUI atlas */
    public static void sprite(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
        //? if <1.21 {
        /*com.alexguha.masterwork.legacy.WidgetSprites.draw(graphics, sprite, x, y, width, height);   // no GUI atlas yet
        *///?} else if >=1.21.11 {
        /*graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
        *///?} else {
        graphics.blitSprite(sprite, x, y, width, height);
        //?}
    }

    /** A colour laid over what is drawn there already, items included (a hovered tile, a ghost's fade) */
    public static void overlay(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        //? if >=1.21.11 {
        /*graphics.fill(x1, y1, x2, y2, color);   // drawn in order: over the item drawn before
        *///?} else {
        graphics.fill(RenderType.guiOverlay(), x1, y1, x2, y2, color);
        //?}
    }

    /** The recipe book's fade over a ghost item */
    public static void ghostOverlay(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        //? if >=1.21.11 {
        /*graphics.fill(x1, y1, x2, y2, color);
        *///?} else {
        graphics.fill(RenderType.guiGhostRecipeOverlay(), x1, y1, x2, y2, color);
        //?}
    }

    /** A tooltip of these lines at the mouse */
    public static void tooltip(GuiGraphics graphics, Font font, List<Component> lines, int x, int y) {
        //? if >=1.21.11 {
        /*graphics.setComponentTooltipForNextFrame(font, lines, x, y);
        *///?} else {
        graphics.renderComponentTooltip(font, lines, x, y);
        //?}
    }

    /** Draws from {@code (x, y)} on, until {@link #pop} */
    public static void push(GuiGraphics graphics, float x, float y) {
        //? if >=1.21.11 {
        /*graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        *///?} else {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        //?}
    }

    /** Text drawn over items: raised in front of them before 1.21.6, which draws in order */
    public static void pushInFront(GuiGraphics graphics) {
        //? if >=1.21.11 {
        /*graphics.pose().pushMatrix();
        *///?} else {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        //?}
    }

    public static void pop(GuiGraphics graphics) {
        //? if >=1.21.11 {
        /*graphics.pose().popMatrix();
        *///?} else {
        graphics.pose().popPose();
        //?}
    }

    /** Shows or hides a widget (a public field before 26.4) */
    public static void show(AbstractWidget widget, boolean shown) {
        //? if >=26.4 {
        /*widget.setVisible(shown);
        *///?} else {
        widget.visible = shown;
        //?}
    }

    public static boolean shown(AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }
}
