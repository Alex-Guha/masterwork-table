/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.compat.claims;

import com.alexguha.masterwork.compat.claims.ClaimCheck;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import twilightforest.util.landmarks.LandmarkUtil;
import twilightforest.world.components.structures.util.ProgressionPiece;
import twilightforest.world.components.structures.util.ProgressionStructure;

/**
 * Twilight Forest: a progression structure (a tower, a labyrinth) keeps a player without its advancements from using
 * anything in its protected pieces, as its own right-click handler does. That handler is private and also tells nearby
 * players: its check is made again here from public parts, telling no one. Creative and spectator players pass.
 */
public final class TwilightForest implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player.getAbilities().instabuild || player.isSpectator() || !LandmarkUtil.isProgressionEnforced(level)) {
            return true;
        }
        Optional<StructureStart> start = LandmarkUtil.locateNearestLandmarkStart(level, pos.getX() >> 4, pos.getZ() >> 4);
        if (start.isEmpty() || !(start.get().getStructure() instanceof ProgressionStructure structure)) {
            return true;
        }
        boolean protectedHere = start.get().getPieces().stream().anyMatch(piece -> piece.getBoundingBox().isInside(pos)
            && !(piece instanceof ProgressionPiece progression && !progression.isComponentProtected()));
        return !protectedHere || structure.doesPlayerHaveRequiredAdvancements(player);
    }
}
