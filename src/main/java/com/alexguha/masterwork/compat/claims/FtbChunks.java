/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.claims;

import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.ClaimedChunkManager;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.Protection;
import dev.ftb.mods.ftbchunks.api.ProtectionPolicy;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/**
 * FTB Chunks: its interaction check repeated through its API, since its own entry point tells the player "action
 * prevented" each time it refuses. A player with protection bypass may use anything, unclaimed chunks are open, and a
 * claimed one is open to whom the claim's block-interaction policy allows. Not repeated: the world settings that are
 * not in its API (protection switched off, which this check is then stricter than; no-wilderness worlds, laxer).
 */
public final class FtbChunks implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        FTBChunksAPI.API api = FTBChunksAPI.api();
        if (!api.isManagerLoaded()) {
            return true;
        }
        ClaimedChunkManager manager = api.getManager();
        if (manager.getBypassProtection(player.getUUID())) {
            return true;
        }
        ClaimedChunk chunk = manager.getChunk(new ChunkDimPos(level, pos));
        if (chunk == null) {
            return true;
        }
        // the protection FTB Chunks itself applies to a right-click on a block: on Fabric one setting covers editing and
        // interacting (the team's block_edit_and_interact_mode), elsewhere interacting has its own
        //? if fabric {
        /*ProtectionPolicy policy = Protection.EDIT_AND_INTERACT_BLOCK.getProtectionPolicy(player, pos, InteractionHand.MAIN_HAND, chunk, null);
        *///?} else {
        ProtectionPolicy policy = Protection.INTERACT_BLOCK.getProtectionPolicy(player, pos, InteractionHand.MAIN_HAND, chunk, null);
        //?}
        return policy.isOverride() && !policy.shouldPreventInteraction();
    }
}
