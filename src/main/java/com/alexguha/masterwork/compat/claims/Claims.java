/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.compat.claims;

import com.alexguha.masterwork.MasterworkTable;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

/**
 * Whether the claim mods present let a player use a block, as they would let them open it by hand. NeoForge has no
 * common permission API, and a fake right-click would reach every mod listening for one, so each claim mod is asked
 * through its own API, by a class loaded only when that mod is.
 */
public final class Claims {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static List<ClaimCheck> checks;

    private Claims() {
    }

    /** Each mod's check, by its mod id: made only when that mod is loaded */
    private static final Map<String, Supplier<ClaimCheck>> KNOWN = new LinkedHashMap<>();

    static {
        KNOWN.put("openpartiesandclaims", () -> new OpenPartiesAndClaims());
        KNOWN.put("ftbchunks", () -> new FtbChunks());
        // protection mods that guard storage only on a right-click, asked the same way
        KNOWN.put("flan", () -> new Flan());
        KNOWN.put("yawp", () -> new Yawp());
        KNOWN.put("twilightforest", () -> new TwilightForest());
    }

    /** Adds a protection mod's check, from a loader's own code (for mods on that loader only), before any table counts */
    public static void register(String modId, Supplier<ClaimCheck> check) {
        KNOWN.put(modId, check);
    }

    private static List<ClaimCheck> checks() {
        if (checks == null) {
            List<ClaimCheck> found = new ArrayList<>();
            KNOWN.forEach((modId, check) -> {
                if (MasterworkTable.platform().isModLoaded(modId)) {
                    found.add(new Guarded(modId, check.get()));
                    LOGGER.info("Storage {} protects is used only by those it lets in", modId);
                }
            });
            checks = List.copyOf(found);
        }
        return checks;
    }

    public static boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        for (ClaimCheck check : checks()) {
            if (!check.mayUse(player, level, pos)) {
                return false;
            }
        }
        return true;
    }

    /**
     * A check that fails closed: if the claim mod's API is not what we were built against (a later version changed it),
     * no storage counts while that mod is present, rather than all of it, claimed or not. Logged once.
     */
    private static final class Guarded implements ClaimCheck {
        private final String modId;
        private final ClaimCheck check;
        private boolean broken;

        Guarded(String modId, ClaimCheck check) {
            this.modId = modId;
            this.check = check;
        }

        @Override
        public boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
            if (broken) {
                return false;
            }
            try {
                return check.mayUse(player, level, pos);
            } catch (LinkageError | RuntimeException e) {
                broken = true;
                LOGGER.error("Can't ask {} about its claims; the table uses no storage around it until this is fixed", modId, e);
                return false;
            }
        }
    }
}
