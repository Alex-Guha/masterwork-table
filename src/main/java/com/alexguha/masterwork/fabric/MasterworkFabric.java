/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric;

import com.alexguha.masterwork.MasterworkTable;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;

/** The Fabric entry point: hands over to {@link MasterworkTable} with Fabric's side of the platform layer. */
public final class MasterworkFabric implements ModInitializer {
    private static FabricPlatform platform;

    /** Fabric's side of the platform layer, for our Fabric mixins and the client entry point */
    public static FabricPlatform platform() {
        return platform;
    }

    @Override
    public void onInitialize() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(MasterworkTable.MODID).orElseThrow();
        CustomValue tree = mod.getMetadata().getCustomValue(MasterworkTable.MODID + ":source_tree");
        platform = new FabricPlatform();
        MasterworkTable.init(mod.getMetadata().getVersion().getFriendlyString(),
            tree == null ? "unknown" : tree.getAsString(), platform);
    }
}
