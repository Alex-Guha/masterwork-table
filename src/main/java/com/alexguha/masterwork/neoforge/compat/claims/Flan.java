/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.compat.claims;

import com.alexguha.masterwork.compat.claims.ClaimCheck;
import io.github.flemmli97.flan.api.ClaimHandler;
import io.github.flemmli97.flan.api.permission.BuiltinPermission;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Flan: a claim's permission to open containers, asked without the message Flan shows a player it refuses */
public final class Flan implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return ClaimHandler.getPermissionStorage(level).getForPermissionCheck(pos)
            .canInteract(player, BuiltinPermission.OPENCONTAINER, pos, false);
    }
}
