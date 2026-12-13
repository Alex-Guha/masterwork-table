/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.compat.claims.Claims;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;

/** The Fabric entry point: hands over to {@link MasterworkTable} with Fabric's side of the platform layer. */
public final class MasterworkFabric implements ModInitializer {
    private static FabricPlatform platform;

    /**
     * Fabric's side of the platform layer, for our Fabric mixins and the client entry point; made on first use, since
     * Fabric runs different mods' entry points in no set order (the GameTest mod's may come first)
     */
    public static synchronized FabricPlatform platform() {
        if (platform == null) {
            platform = new FabricPlatform();
        }
        return platform;
    }

    @Override
    public void onInitialize() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(MasterworkTable.MODID).orElseThrow();
        CustomValue tree = mod.getMetadata().getCustomValue(MasterworkTable.MODID + ":source_tree");
        // Fabric's common protection API, which its claim mods implement
        Claims.register("common-protection-api", "com.alexguha.masterwork.fabric.compat.claims.CommonProtectionCheck");
        // Hey That's Mine's locks, which neither vanilla's lock nor its protection provider tells us of
        Claims.register("htm", "com.alexguha.masterwork.fabric.compat.claims.HtmLocks");
        MasterworkTable.init(mod.getMetadata().getVersion().getFriendlyString(),
            tree == null ? "unknown" : tree.getAsString(), platform());
    }
}
