/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge;

import com.alexguha.masterwork.MasterworkTable;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** The Forge entry point (Minecraft 1.20.1): registers with Forge and hands over to {@link MasterworkTable}. */
@Mod(MasterworkTable.MODID)
public final class MasterworkForge {
    public MasterworkForge() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ForgeConfig.SPEC);
        CraftingHelper.register(ConfigCondition.Serializer.INSTANCE);
        MasterworkTable.init(container.getModInfo().getVersion().toString(),
            container.getModInfo().getModProperties().get("source_tree"), new ForgePlatform(modEventBus));
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.alexguha.masterwork.forge.client.MasterworkForgeClient.init(modEventBus));
    }
}
