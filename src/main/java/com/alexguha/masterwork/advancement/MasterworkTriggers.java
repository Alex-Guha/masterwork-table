/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.advancement;

import com.alexguha.masterwork.platform.Platform;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;

/** Our criterion triggers, for packs to build advancements on the table */
public final class MasterworkTriggers {
    public static Supplier<OpenedTableTrigger> OPENED_TABLE;
    public static Supplier<CraftedAtTableTrigger> CRAFTED_AT_TABLE;

    private MasterworkTriggers() {
    }

    public static void register(Platform platform) {
        //? if <1.21 {
        /*// no registry of triggers before 1.20.2: vanilla's list, now (still before any advancement loads)
        OpenedTableTrigger opened = net.minecraft.advancements.CriteriaTriggers.register(new OpenedTableTrigger());
        CraftedAtTableTrigger crafted = net.minecraft.advancements.CriteriaTriggers.register(new CraftedAtTableTrigger());
        OPENED_TABLE = () -> opened;
        CRAFTED_AT_TABLE = () -> crafted;
        *///?} else {
        OPENED_TABLE = platform.register(Registries.TRIGGER_TYPE, "opened_table", OpenedTableTrigger::new);
        CRAFTED_AT_TABLE = platform.register(Registries.TRIGGER_TYPE, "crafted_at_table", CraftedAtTableTrigger::new);
        //?}
    }
}
