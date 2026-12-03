/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.mixin;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.recipe.Exclusivity;
import net.minecraft.server.ReloadableServerResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Exclusivity's main pass, after every load: item tags are bound by now and every reload listener has run, and nothing
 * has yet been told the data changed. Mods that cache recipes here (Lychee does, at {@code Blocks.rebuildCache}) or on
 * the loader's tags-updated event see the recipes already removed.
 */
@Mixin(ReloadableServerResources.class)
public abstract class ReloadableServerResourcesMixin {
    @Inject(method = "updateRegistryTags()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;invalidateCache()V"))
    private void masterwork$exclusivity(CallbackInfo ci) {
        ReloadableServerResources resources = (ReloadableServerResources) (Object) this;
        Exclusivity.apply(resources.getRecipeManager(), resources.fullRegistries().get(),
            MasterworkTable.platform().config().exclusiveMode());
    }
}
