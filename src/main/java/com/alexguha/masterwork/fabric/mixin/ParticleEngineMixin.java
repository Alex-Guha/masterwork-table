/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.mixin;

import com.alexguha.masterwork.client.BlockParticles;
import com.alexguha.masterwork.fabric.client.MasterworkFabricClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A full block's break particles for our blocks of several boxes ({@link BlockParticles}), as NeoForge's extension does */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Shadow
    protected ClientLevel level;

    @Inject(method = "destroy(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
        at = @At("HEAD"), cancellable = true)
    private void masterwork$destroy(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (level != null && MasterworkFabricClient.destroysAsFullBlock(state)) {
            BlockParticles.destroyAsFullBlock(level, pos, state, (ParticleEngine) (Object) this);
            ci.cancel();
        }
    }
}
