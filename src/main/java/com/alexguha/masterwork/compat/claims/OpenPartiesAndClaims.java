/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.claims;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import xaero.pac.common.server.api.OpenPACServerAPI;

/**
 * Open Parties and Claims: its own check for a right click on the block, with an empty hand (the answer must not
 * change with what the player holds) and its messages off.
 */
public final class OpenPartiesAndClaims implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return !OpenPACServerAPI.get(level.getServer()).getChunkProtection()
            .onBlockInteraction(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, level, pos, Direction.UP, false, false);
    }
}
