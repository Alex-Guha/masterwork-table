/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge.client;

import com.alexguha.masterwork.client.BlockParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientBlockExtensions;

/** The table breaks into a full block's particles, whatever its shape ({@link BlockParticles}); Forge 1.20.1 */
public final class TableClientExtensions implements IClientBlockExtensions {
    public static final TableClientExtensions INSTANCE = new TableClientExtensions();

    private TableClientExtensions() {
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine engine) {
        if (level instanceof ClientLevel client) {
            BlockParticles.destroyAsFullBlock(client, pos, state, engine);
            return true;
        }
        return false;
    }
}
