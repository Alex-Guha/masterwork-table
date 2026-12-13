/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.mixin;

import com.alexguha.masterwork.fabric.MasterworkFabric;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Exclusivity's early pass on Fabric ({@code Platform.onRecipesLoaded}): right after the manager takes the loaded
 * recipes, which comes before every mod's reload listener (Fabric runs them after vanilla's)
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At("TAIL"))
    private void masterwork$recipesLoaded(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources,
                                          ProfilerFiller profiler, CallbackInfo ci) {
        MasterworkFabric.platform().recipesLoaded((RecipeManager) (Object) this, registries);
    }
}
