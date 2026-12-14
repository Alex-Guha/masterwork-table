/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.mixin;

import com.alexguha.masterwork.client.MasterworkScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The table's ghosts on 1.20.1, where a screen can't draw its own slots ({@code renderSlot} is private; later versions
 * override it, {@code MasterworkScreen.renderSlot}). Listed by the Forge build
 */
@Mixin(AbstractContainerScreen.class)
public abstract class GhostSlotRenderMixin {
    @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
    private void masterwork$drawGhost(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        if ((Object) this instanceof MasterworkScreen screen && screen.drawGhost(graphics, slot, slot.x, slot.y)) {
            ci.cancel();
        }
    }
}
