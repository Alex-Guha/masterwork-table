/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.rrv.mixin;

import com.alexguha.masterwork.compat.rrv.MasterworkRrvRecipe;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * RRV draws a slot's count with vanilla's item decorations, which print the stack's own count; our cells hold single
 * items (a stack can't say 10,000, and RRV may hand its stacks out), so the count our recipe asks for is given as the
 * decoration's text, as the table's menu draws it ("10k"): over the item, where vanilla draws counts
 */
@Mixin(value = RecipeViewScreen.class, remap = false)
abstract class RecipeViewScreenMixin {
    // vanilla's method was renamed in 26.1 (its class too, by our replacement)
    //? if >=26.1 {
    /*@ModifyArg(method = "extractSlot", remap = false, at = @At(value = "INVOKE", remap = true,
        target = "Lnet/minecraft/client/gui/GuiGraphics;itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"),
        index = 4)
    *///?} else {
    @ModifyArg(method = "extractSlot", remap = false, at = @At(value = "INVOKE", remap = true,
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"),
        index = 4)
    //?}
    private String masterwork$count(Font font, ItemStack stack, int x, int y, String text) {
        String count = MasterworkRrvRecipe.countText(stack);
        return count != null ? count : text;
    }
}
