/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.compat.claims;

import com.alexguha.masterwork.compat.claims.ClaimCheck;
import com.github.fabricservertools.htm.api.LockableObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
/*import com.github.fabricservertools.htm.lock.HTMContainerLock;
import java.util.Optional;
*///?} else {
import com.github.fabricservertools.htm.HTMContainerLock;
//?}

/**
 * Hey That's Mine: a container its owner locked (its own lock, not vanilla's, and its Common Protection API provider
 * doesn't answer for opening) is used only by those its lock lets in: the owner (or an HTM admin), or whom the lock
 * type admits (trusted players; anyone, for a public lock). Asked through the owner and lock type themselves: the
 * lock's own opening check messages the player and plays a sound when it refuses (1.1).
 */
public final class HtmLocks implements ClaimCheck {
    @Override
    public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof LockableObject lockable)) {
            return true;
        }
        //? if >=1.21.11 {
        /*Optional<HTMContainerLock> lock = lockable.getLock();
        return lock.isEmpty() || lock.get().isOwner(player) || lock.get().lockData().canOpen(player, lock.get());
        *///?} else {
        HTMContainerLock lock = lockable.getLock();
        return lock == null || !lock.isLocked() || lock.isOwner(player) || lock.getType().canOpen(player, lock);
        //?}
    }
}
