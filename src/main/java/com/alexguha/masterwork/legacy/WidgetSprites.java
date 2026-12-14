/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import com.alexguha.masterwork.platform.Ids;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Vanilla's {@code WidgetSprites} (1.20.2): a widget's sprites when enabled, disabled and hovered. 1.20.1 has no
 * sprite atlas for the GUI, so a sprite is drawn by {@link #draw}: ours are plain textures under
 * {@code textures/gui/sprites/}, vanilla's recipe book's are regions of its textures of the time.
 */
public record WidgetSprites(ResourceLocation enabled, ResourceLocation disabled, ResourceLocation enabledFocused) {
    /** Vanilla's recipe book button ({@code RecipeBookComponent.RECIPE_BUTTON_SPRITES} from 1.20.2) */
    public static final WidgetSprites RECIPE_BUTTON = new WidgetSprites(
        Ids.vanilla("recipe_book/button"), Ids.vanilla("recipe_book/button_highlighted"));

    public WidgetSprites(ResourceLocation enabled, ResourceLocation enabledFocused) {
        this(enabled, enabled, enabledFocused);
    }

    public ResourceLocation get(boolean isEnabled, boolean focused) {
        return isEnabled ? (focused ? enabledFocused : enabled) : disabled;
    }

    /** Where 1.20.1 keeps vanilla's sprites: a texture and the region's corner in it */
    private record Region(ResourceLocation texture, int u, int v) {
    }

    private static final ResourceLocation BOOK = Ids.vanilla("textures/gui/recipe_book.png");
    private static final Map<ResourceLocation, Region> VANILLA = Map.ofEntries(
        Map.entry(Ids.vanilla("recipe_book/button"), new Region(Ids.vanilla("textures/gui/recipe_button.png"), 0, 0)),
        Map.entry(Ids.vanilla("recipe_book/button_highlighted"), new Region(Ids.vanilla("textures/gui/recipe_button.png"), 0, 19)),
        Map.entry(Ids.vanilla("recipe_book/filter_disabled"), new Region(BOOK, 152, 41)),
        Map.entry(Ids.vanilla("recipe_book/filter_disabled_highlighted"), new Region(BOOK, 152, 59)),
        Map.entry(Ids.vanilla("recipe_book/filter_enabled"), new Region(BOOK, 180, 41)),
        Map.entry(Ids.vanilla("recipe_book/filter_enabled_highlighted"), new Region(BOOK, 180, 59)),
        Map.entry(Ids.vanilla("recipe_book/page_forward"), new Region(BOOK, 1, 208)),
        Map.entry(Ids.vanilla("recipe_book/page_forward_highlighted"), new Region(BOOK, 1, 226)),
        Map.entry(Ids.vanilla("recipe_book/page_backward"), new Region(BOOK, 14, 208)),
        Map.entry(Ids.vanilla("recipe_book/page_backward_highlighted"), new Region(BOOK, 14, 226)),
        Map.entry(Ids.vanilla("recipe_book/slot_craftable"), new Region(BOOK, 29, 206)),
        Map.entry(Ids.vanilla("recipe_book/slot_uncraftable"), new Region(BOOK, 54, 206)));

    /** Draws a sprite as 1.20.2 would from its atlas */
    public static void draw(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
        Region region = VANILLA.get(sprite);
        if (region != null) {
            graphics.blit(region.texture(), x, y, region.u(), region.v(), width, height);
        } else {
            ResourceLocation texture = new ResourceLocation(sprite.getNamespace(), "textures/gui/sprites/" + sprite.getPath() + ".png");
            graphics.blit(texture, x, y, 0, 0, width, height, width, height);
        }
    }
}
