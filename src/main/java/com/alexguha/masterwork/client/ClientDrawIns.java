/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.network.DrawIn;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** The draw-ins under way on the client, so that the table's top empties each cell as its items land on it */
public final class ClientDrawIns {
    /** A draw-in, when it started (client game time), and when each cell's last flight lands, in ticks from the start */
    private record Active(Level level, long start, int ticks, int[] landAt) {
    }

    private static final Map<BlockPos, Active> ACTIVE = new HashMap<>();

    private ClientDrawIns() {
    }

    public static void started(Level level, DrawIn drawIn) {
        int[] landAt = new int[9];
        // a cell nothing flies to (fewer flights than ingredients) empties with the last landing
        Arrays.fill(landAt, -1);
        for (int i = 0; i < drawIn.flights().size(); i++) {
            DrawIn.Flight flight = drawIn.flights().get(i);
            landAt[flight.cell()] = Math.max(landAt[flight.cell()], drawIn.start(i) + drawIn.travel(flight));
        }
        for (int cell = 0; cell < landAt.length; cell++) {
            if (landAt[cell] < 0) {
                landAt[cell] = drawIn.landed();
            }
        }
        ACTIVE.put(drawIn.table(), new Active(level, level.getGameTime(), drawIn.ticks(), landAt));
    }

    /** The cells of the table at {@code pos} whose items have all landed by {@code time} (bit {@code n} for cell {@code n}) */
    public static int landedCells(Level level, BlockPos pos, float time) {
        Active active = ACTIVE.get(pos);
        if (active == null) {
            return 0;
        }
        float elapsed = time - active.start();
        if (active.level() != level || elapsed > active.ticks() + 40) {
            ACTIVE.remove(pos);   // long over: the table has cleared, or the player is in another world
            return 0;
        }
        int landed = 0;
        for (int cell = 0; cell < active.landAt().length; cell++) {
            if (elapsed >= active.landAt()[cell]) {
                landed |= 1 << cell;
            }
        }
        return landed;
    }
}
