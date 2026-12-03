/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.compat.claims.Claims;
import com.alexguha.masterwork.neoforge.compat.claims.Flan;
import com.alexguha.masterwork.neoforge.compat.claims.Mffs;
import com.alexguha.masterwork.neoforge.compat.claims.StructuresTweaker;
import com.alexguha.masterwork.neoforge.compat.claims.TwilightForest;
import com.alexguha.masterwork.neoforge.compat.claims.Yawp;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** The NeoForge entry point: registers with NeoForge and hands over to {@link MasterworkTable}. */
@Mod(MasterworkTable.MODID)
public final class MasterworkNeoForge {
    public MasterworkNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, NeoForgeConfig.SPEC);
        // protection mods on NeoForge only, asked as the claim mods are
        Claims.register("mffs", () -> new Mffs());
        Claims.register("twilightforest", () -> new TwilightForest());
        Claims.register("flan", () -> new Flan());
        Claims.register("yawp", () -> new Yawp());
        Claims.register("structures_tweaker", () -> new StructuresTweaker());
        MasterworkTable.init(modContainer.getModInfo().getVersion().toString(),
            modContainer.getModInfo().getModProperties().get("source_tree"), new NeoForgePlatform(modEventBus));
    }
}
