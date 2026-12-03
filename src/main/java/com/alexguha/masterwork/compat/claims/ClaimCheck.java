/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.claims;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** One claim mod's answer to whether a player may use the block at a position, asked quietly: nothing sent, nothing logged */
public interface ClaimCheck {
    boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos);
}
