/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.claims;

import de.z0rdak.yawp.api.FlagEvaluator;
//? if >=1.21.11 && <26.1 {
/*import de.z0rdak.yawp.api.events.region.FlagCheckEvent;
*///?} else {
import de.z0rdak.yawp.api.events.flag.FlagCheckRequest;
//?}
import de.z0rdak.yawp.core.flag.FlagState;
import de.z0rdak.yawp.core.flag.RegionFlag;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;

/**
 * YAWP: a region's flags against using blocks, and against opening containers, as its own right-click handler checks
 * them. Evaluated directly: its processing step posts a result event, which YAWP may log or tell the player.
 */
public final class Yawp implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return !denied(player, level, pos, RegionFlag.USE_BLOCKS)
            && !(level.getBlockEntity(pos) instanceof BaseContainerBlockEntity && denied(player, level, pos, RegionFlag.CONTAINER_ACCESS));
    }

    private static boolean denied(ServerPlayer player, ServerLevel level, BlockPos pos, RegionFlag flag) {
        // YAWP's 1.21.11 build (0.6.2) names the request an event; its builds before and after (0.6.4) don't
        //? if >=1.21.11 && <26.1 {
        /*return FlagEvaluator.evaluate(new FlagCheckEvent(pos, flag, level.dimension(), player)).getFlagState() == FlagState.DENIED;
        *///?} else {
        return FlagEvaluator.evaluate(new FlagCheckRequest(pos, flag, level.dimension(), player)).getFlagState() == FlagState.DENIED;
        //?}
    }
}
