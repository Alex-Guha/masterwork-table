/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Break particles for a block whose shape is several boxes: vanilla spawns at least 2×2×2 for each box, so the table's
 * seven made about three times a full block's. These are a full block's, 4×4×4 over the whole cube, as vanilla lays them.
 */
public final class BlockParticles {
    private static final int PER_SIDE = 4;

    private BlockParticles() {
    }

    public static void destroyAsFullBlock(ClientLevel level, BlockPos pos, BlockState state, ParticleEngine engine) {
        for (int x = 0; x < PER_SIDE; x++) {
            for (int y = 0; y < PER_SIDE; y++) {
                for (int z = 0; z < PER_SIDE; z++) {
                    double dx = (x + 0.5) / PER_SIDE;
                    double dy = (y + 0.5) / PER_SIDE;
                    double dz = (z + 0.5) / PER_SIDE;
                    engine.add(new TerrainParticle(level, pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz,
                        dx - 0.5, dy - 0.5, dz - 0.5, state, pos)
                        //? if neoforge {
                        .updateSprite(state, pos)
                        //?}
                    );
                }
            }
        }
    }
}
