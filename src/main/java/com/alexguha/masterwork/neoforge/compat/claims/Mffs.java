/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.compat.claims;

import com.alexguha.masterwork.compat.claims.ClaimCheck;
import dev.su5ed.mffs.api.security.InterdictionMatrix;
import dev.su5ed.mffs.util.Fortron;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Modular Force Field System: an interdiction matrix's block access keeps out players without the permission, as its
 * own right-click handler does (creative players pass). Its five-argument check, which weighs the matrix's modules;
 * the four-argument one ignores them and refuses more than MFFS does.
 */
public final class Mffs implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player.isCreative()) {
            return true;
        }
        InterdictionMatrix matrix = Fortron.getNearestInterdictionMatrix(level, pos);
        return matrix == null || Fortron.hasPermission(level, pos, matrix, Fortron.Action.RIGHT_CLICK_BLOCK, player);
    }
}
