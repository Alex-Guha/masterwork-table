/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.client;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.client.BlockParticles;
import com.alexguha.masterwork.client.MasterworkClient;
import com.alexguha.masterwork.platform.ClientPlatform;
import java.util.function.Supplier;
//? if >=1.21.11 {
/*import java.util.function.Function;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** The NeoForge client entry point: loaded on clients only, after the common one */
@Mod(value = MasterworkTable.MODID, dist = Dist.CLIENT)
public final class MasterworkNeoForgeClient {
    public MasterworkNeoForgeClient(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, MasterworkConfigScreen::create);
        MasterworkClient.init(new ClientPlatform() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(
                    Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
                modEventBus.addListener(RegisterMenuScreensEvent.class, event -> event.register(type.get(), screen));
            }

            //? if >=1.21.11 {
            /*@Override
            public <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
                    Supplier<BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> provider) {
                modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                    event -> event.registerBlockEntityRenderer(type.get(), provider));
            }
            *///?} else {
            @Override
            public <T extends BlockEntity> void registerBlockEntityRenderer(Supplier<BlockEntityType<T>> type,
                                                                            BlockEntityRendererProvider<T> provider) {
                modEventBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                    event -> event.registerBlockEntityRenderer(type.get(), provider));
            }
            //?}

            //? if >=1.21.11 {
            /*@Override
            public void registerParticleGroup(ParticleRenderType type, Function<ParticleEngine, ParticleGroup<?>> factory) {
                modEventBus.addListener(RegisterParticleGroupsEvent.class, event -> event.register(type, factory));
            }

            *///?}
            @Override
            public void destroyParticlesAsFullBlock(Supplier<? extends Block> block) {
                modEventBus.addListener(RegisterClientExtensionsEvent.class, event -> event.registerBlock(new IClientBlockExtensions() {
                    @Override
                    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine engine) {
                        if (level instanceof ClientLevel client && state.is(block.get())) {
                            BlockParticles.destroyAsFullBlock(client, pos, state, engine);
                            return true;
                        }
                        return false;
                    }
                }, block.get()));
            }
        });
    }
}
