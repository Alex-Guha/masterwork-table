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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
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

    /**
     * Each mod's check, by its mod id: the check's class, made only when that mod is loaded. By name, since a node is
     * built without the checks of mods it doesn't have (stonecutter.gradle.kts, compatSources)
     */
    private static final Map<String, String> KNOWN = new LinkedHashMap<>();

    static {
        KNOWN.put("openpartiesandclaims", "com.alexguha.masterwork.compat.claims.OpenPartiesAndClaims");
        KNOWN.put("ftbchunks", "com.alexguha.masterwork.compat.claims.FtbChunks");
        // protection mods that guard storage only on a right-click, asked the same way
        KNOWN.put("flan", "com.alexguha.masterwork.compat.claims.Flan");
        KNOWN.put("yawp", "com.alexguha.masterwork.compat.claims.Yawp");
        KNOWN.put("twilightforest", "com.alexguha.masterwork.compat.claims.TwilightForest");
        // NeoForge and Forge only
        KNOWN.put("mffs", "com.alexguha.masterwork.compat.claims.Mffs");
        KNOWN.put("structures_tweaker", "com.alexguha.masterwork.compat.claims.StructuresTweaker");
    }

    /** Adds a protection mod's check, from a loader's own code (for mods on that loader only), before any table counts */
    public static void register(String modId, String checkClass) {
        KNOWN.put(modId, checkClass);
    }

    private static List<ClaimCheck> checks() {
        if (checks == null) {
            List<ClaimCheck> found = new ArrayList<>();
            KNOWN.forEach((modId, checkClass) -> {
                if (MasterworkTable.platform().isModLoaded(modId)) {
                    ClaimCheck check = make(modId, checkClass);
                    if (check != null) {
                        found.add(new Guarded(modId, check));
                        LOGGER.info("Storage {} protects is used only by those it lets in", modId);
                    }
                }
            });
            checks = List.copyOf(found);
        }
        return checks;
    }

    /**
     * The check, or null if this build has none for the mod: this Minecraft version and loader are built without it
     * (no build of that mod to compile against), so the mod's storage counts as with any claim mod we don't know
     */
    private static @Nullable ClaimCheck make(String modId, String checkClass) {
        try {
            return Class.forName(checkClass).asSubclass(ClaimCheck.class).getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            LOGGER.warn("{} is loaded, but this build of the table has no check for it: its protections don't apply to "
                + "the table's storage", modId);
            return null;
        } catch (ReflectiveOperationException | LinkageError e) {
            // the mod's API is not what we were built against: fail closed, as Guarded does
            LOGGER.error("The table's check for {} could not be made; no storage counts while it is loaded", modId, e);
            return (player, level, pos) -> false;
        }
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
