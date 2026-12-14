/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.compat.claims;

import com.alexguha.masterwork.compat.claims.ClaimCheck;
import eu.pb4.common.protection.api.CommonProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Common Protection API, which Fabric's claim mods implement (GOML Reserved, Flan, and others): may the player use the
 * block as if they opened it by hand. Its providers answer without telling the player anything. Loaded only when the
 * API is (a claim mod bundles it); we bundle nothing.
 */
public final class CommonProtectionCheck implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        //? if >=26.1 {
        /*return CommonProtection.canInteractBlock(level, pos, player.nameAndId(), player);   // 2.0.0
        *///?} else {
        return CommonProtection.canInteractBlock(level, pos, player.getGameProfile(), player);
        //?}
    }
}
