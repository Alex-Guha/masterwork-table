/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.forge.client;

import com.alexguha.masterwork.client.ConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import com.alexguha.masterwork.client.MasterworkClient;
import com.alexguha.masterwork.platform.ClientPlatform;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The Forge client side (1.20.1): loaded on clients only, from the common entry point */
public final class MasterworkForgeClient {
    private MasterworkForgeClient() {
    }

    public static void init(IEventBus modEventBus) {
        // Forge's Config button opens our screen (Forge has no screen for a config spec of its own)
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ConfigScreen(parent)));
        MasterworkClient.init(new ClientPlatform() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(
                    Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
                modEventBus.addListener((FMLClientSetupEvent event) ->
                    event.enqueueWork(() -> MenuScreens.register(type.get(), screen)));
            }

            @Override
            public <T extends BlockEntity> void registerBlockEntityRenderer(Supplier<BlockEntityType<T>> type,
                                                                            BlockEntityRendererProvider<T> provider) {
                modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                    event.registerBlockEntityRenderer(type.get(), provider));
            }

            /** On Forge 1.20.1 the block gives its client extensions itself ({@link TableClientExtensions}) */
            @Override
            public void destroyParticlesAsFullBlock(Supplier<? extends Block> block) {
            }
        });
    }
}
