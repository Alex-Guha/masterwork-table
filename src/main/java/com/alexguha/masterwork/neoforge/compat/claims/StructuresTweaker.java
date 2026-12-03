/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.compat.claims;

import com.alexguha.masterwork.compat.claims.ClaimCheck;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Structures Tweaker: a pack's rules against interacting with blocks in a structure (a block blacklist or whitelist,
 * or none at all), as its own right-click handler applies them, through the same entry point (it handles creative
 * bypass and defeated structures itself). Only where a structure is: elsewhere its lookup would read every structure.
 */
public final class StructuresTweaker implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.structureManager().hasAnyStructureAt(pos)) {
            return true;
        }
        String block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
        AtomicBoolean denied = new AtomicBoolean();
        com.leclowndu93150.structures_tweaker.StructuresTweaker.getEventHandler().handleStructureEvent(level, pos, player,
            (structure, flags) -> {
                if (flags.getInteractionWhitelist().contains(block)) {
                    return false;
                }
                denied.set(flags.getInteractionBlacklist().contains(block) || !flags.canInteract());
                return denied.get();
            });
        return !denied.get();
    }
}
