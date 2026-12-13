/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client.compat;

import com.alexguha.masterwork.MasterworkTable;
import net.minecraft.world.phys.Vec3;

/**
 * Where a point of the level is seen this frame, through the ship mod loaded (Sable, {@link SableShips}), or the point
 * itself. The ship mod's class by name, since a node is built without it when that mod has no build for it.
 */
public final class Ships {
    /** Where a point is seen: a ship mod's own answer */
    public interface View {
        Vec3 seenAt(Vec3 pos, float partialTick);
    }

    private static View view;

    private Ships() {
    }

    public static Vec3 seenAt(Vec3 pos, float partialTick) {
        if (view == null) {
            view = load();
        }
        return view.seenAt(pos, partialTick);
    }

    private static View load() {
        if (MasterworkTable.platform().isModLoaded("sablecompanion")) {
            try {
                return Class.forName("com.alexguha.masterwork.client.compat.SableShips").asSubclass(View.class)
                    .getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException | LinkageError e) {
                MasterworkTable.LOGGER.warn("Sable is loaded, but this build of the table can't follow its ships", e);
            }
        }
        return (pos, partialTick) -> pos;
    }
}
