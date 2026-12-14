/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.compat.claims.Claims;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** The NeoForge entry point: registers with NeoForge and hands over to {@link MasterworkTable}. */
@Mod(MasterworkTable.MODID)
public final class MasterworkNeoForge {
    public MasterworkNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        //? if >=26.1 {
        /*// LOCAL is FML's COMMON renamed (loaded on both sides, not synced); the file keeps its name
        modContainer.registerConfig(ModConfig.Type.LOCAL, NeoForgeConfig.SPEC, MasterworkTable.MODID + "-common.toml");
        *///?} else {
        modContainer.registerConfig(ModConfig.Type.COMMON, NeoForgeConfig.SPEC);
        //?}
        // protection mods on NeoForge only, asked as the claim mods are
        Claims.register("mffs", "com.alexguha.masterwork.neoforge.compat.claims.Mffs");
        Claims.register("structures_tweaker", "com.alexguha.masterwork.neoforge.compat.claims.StructuresTweaker");
        MasterworkTable.init(modContainer.getModInfo().getVersion().toString(),
            modContainer.getModInfo().getModProperties().get("source_tree"), new NeoForgePlatform(modEventBus));
    }
}
