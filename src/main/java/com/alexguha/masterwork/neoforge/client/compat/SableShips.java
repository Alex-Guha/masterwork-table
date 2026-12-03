/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.client.compat;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.world.phys.Vec3;

/**
 * Sable's ships, through Sable Companion: a ship's blocks live in a plot far away, and are drawn where its pose puts
 * them. Loaded only when the companion is (Sable bundles it).
 */
public final class SableShips {
    private SableShips() {
    }

    /** Where a point is seen this frame: carried by its ship's pose, or the point itself off any ship */
    public static Vec3 seenAt(Vec3 pos, float partialTick) {
        ClientSubLevelAccess ship = SableCompanion.INSTANCE.getContainingClient(pos);
        // the pose is the ship's own, changed every frame: used at once, never kept
        return ship == null ? pos : ship.renderPose(partialTick).transformPosition(pos);
    }
}
