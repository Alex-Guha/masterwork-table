/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.mixin;

import com.alexguha.masterwork.recipe.RecipesLoaded;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.11 {
/*import net.minecraft.world.item.crafting.RecipeMap;
*///?} else {
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
//?}

/**
 * Exclusivity's early pass ({@link RecipesLoaded}) before 26.1: right after the manager takes the loaded recipes, which
 * comes before every mod's reload listener on every loader
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    // from 26.1 recipes are a registry's elements, and the manager is made from them when the server's resources are:
    // the early pass is fired there (ReloadableServerResourcesMixin), not by any manager made
    //? if >=1.21 && <26.1 {
    @Shadow
    @Final
    private HolderLookup.Provider registries;
    //?}

    //? if >=1.21.11 && <26.1 {
    /*@Inject(method = "apply(Lnet/minecraft/world/item/crafting/RecipeMap;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("TAIL"))
    private void masterwork$recipesLoaded(RecipeMap recipes, ResourceManager resources, ProfilerFiller profiler,
                                          CallbackInfo ci) {
        RecipesLoaded.fire((RecipeManager) (Object) this, registries);
    }
    *///?} else if >=1.21 && <1.21.11 {
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("TAIL"))
    private void masterwork$recipesLoaded(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources,
                                          ProfilerFiller profiler, CallbackInfo ci) {
        RecipesLoaded.fire((RecipeManager) (Object) this, registries);
    }
    //?} else if <1.21 {
    /*// 1.20.1's manager keeps no registries: the early pass asks only vanilla's own recipe classes, which need none
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("TAIL"))
    private void masterwork$recipesLoaded(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources,
                                          ProfilerFiller profiler, CallbackInfo ci) {
        RecipesLoaded.fire((RecipeManager) (Object) this, net.minecraft.core.RegistryAccess.EMPTY);
    }
    *///?}
}
