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
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Structures Tweaker: a pack's rules against interacting with blocks in a structure (a block blacklist or whitelist,
 * or none at all), as its own right-click handler applies them, through the same entry point (it handles creative
 * bypass and defeated structures itself). Only inside a structure: elsewhere its lookup reads every structure.
 */
public final class StructuresTweaker implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!insideAStructure(level, pos)) {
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

    /**
     * Whether a structure whose reference the chunk holds has this position inside its box. A chunk holds references
     * to every structure crossing its column, far above or below too (a mineshaft under a base), and outside every box
     * Structures Tweaker asks every registered structure, each time: so it is asked only inside one.
     */
    private static boolean insideAStructure(ServerLevel level, BlockPos pos) {
        StructureManager structures = level.structureManager();
        for (Structure structure : structures.getAllStructuresAt(pos).keySet()) {
            if (structures.getStructureAt(pos, structure).isValid()) {
                return true;
            }
        }
        return false;
    }
}
