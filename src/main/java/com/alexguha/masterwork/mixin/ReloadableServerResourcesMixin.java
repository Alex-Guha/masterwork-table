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
    //? if >=26.1 {
    /*/^*
     * Exclusivity's early pass ({@link com.alexguha.masterwork.recipe.RecipesLoaded}) from 26.1: recipes are a
     * registry's elements, loaded with the other reloadable registries, and the manager is made from them here, before
     * every reload listener
     ^/
    @Inject(method = "<init>", at = @At("TAIL"))
    private void masterwork$recipesLoaded(CallbackInfo ci) {
        ReloadableServerResources resources = (ReloadableServerResources) (Object) this;
        com.alexguha.masterwork.recipe.RecipesLoaded.fire(resources.getRecipeManager(), resources.fullRegistries().lookup());
    }

    /^* Masterwork recipes whose result can't be made, once items have their components (the method's second forEach) ^/
    @Inject(method = "updateComponentsAndStaticRegistryTags()V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", ordinal = 1,
            shift = At.Shift.AFTER))
    private void masterwork$checkResults(CallbackInfo ci) {
        ReloadableServerResources resources = (ReloadableServerResources) (Object) this;
        com.alexguha.masterwork.recipe.MasterworkRecipes.dropUnmakeable(resources.getRecipeManager(),
            resources.fullRegistries().lookup());
    }

    *///?}
    //? if >=26.1 {
    /*// right after the tags are bound (the method's first line), before the loader is told and before items get their
    // components (the second forEach): exclusivity reads results without making stacks
    @Inject(method = "updateComponentsAndStaticRegistryTags()V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", ordinal = 0,
            shift = At.Shift.AFTER))
    *///?} else if >=1.21.11 {
    /*// right after the tags are bound (the method's first line), before the loader is told
    @Inject(method = "updateStaticRegistryTags()V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER))
    *///?} else if >=1.21 {
    @Inject(method = "updateRegistryTags()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;invalidateCache()V"))
    //?}
    //? if >=1.21.11 {
    /*private void masterwork$exclusivity(CallbackInfo ci) {
        ReloadableServerResources resources = (ReloadableServerResources) (Object) this;
        Exclusivity.apply(resources.getRecipeManager(), resources.fullRegistries().lookup(),
            MasterworkTable.platform().config().exclusiveMode());
    }
    *///?} else if >=1.21 {
    private void masterwork$exclusivity(CallbackInfo ci) {
        ReloadableServerResources resources = (ReloadableServerResources) (Object) this;
        Exclusivity.apply(resources.getRecipeManager(), resources.fullRegistries().get(),
            MasterworkTable.platform().config().exclusiveMode());
    }
    //?} else {
    /*// 1.20.1: right after the tags are bound, before Forge's tags-updated event and before Lychee's cache, which injects
    // before Blocks.rebuildCache, the next call: after the tags' forEach, ours comes first whichever mixin applies first
    @Inject(method = "updateRegistryTags(Lnet/minecraft/core/RegistryAccess;)V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER))
    private void masterwork$exclusivity(net.minecraft.core.RegistryAccess registries, CallbackInfo ci) {
        Exclusivity.apply(((ReloadableServerResources) (Object) this).getRecipeManager(), registries,
            MasterworkTable.platform().config().exclusiveMode());
    }
    *///?}
}
