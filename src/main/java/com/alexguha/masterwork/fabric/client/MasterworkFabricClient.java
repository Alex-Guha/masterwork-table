/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.client;

import com.alexguha.masterwork.client.MasterworkClient;
import com.alexguha.masterwork.fabric.FabricPlatform;
import com.alexguha.masterwork.fabric.MasterworkFabric;
import com.alexguha.masterwork.platform.ClientPlatform;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Supplier;
//? if >=1.21.11 {
/*import java.util.function.Function;
import net.fabricmc.fabric.api.client.particle.v1.ParticleRendererRegistry;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
*///?}
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The Fabric client entry point: runs on clients only, after the common one */
public final class MasterworkFabricClient implements ClientModInitializer {
    /** The blocks whose break particles are a full block's ({@code ParticleEngineMixin}) */
    private static final Set<Supplier<? extends Block>> FULL_BLOCK_PARTICLES = new CopyOnWriteArraySet<>();

    public static boolean destroysAsFullBlock(BlockState state) {
        for (Supplier<? extends Block> block : FULL_BLOCK_PARTICLES) {
            if (state.is(block.get())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onInitializeClient() {
        FabricPlatform platform = MasterworkFabric.platform();
        platform.clientbound.forEach(MasterworkFabricClient::receive);
        FabricPlatform.setToServer(ClientPlayNetworking::send);
        MasterworkClient.init(new ClientPlatform() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(
                    Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
                MenuScreens.register(type.get(), screen);
            }

            //? if >=1.21.11 {
            /*@Override
            public <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
                    Supplier<BlockEntityType<T>> type, BlockEntityRendererProvider<T, S> provider) {
                BlockEntityRenderers.register(type.get(), provider);
            }

            @Override
            public void registerParticleGroup(ParticleRenderType type, Function<ParticleEngine, ParticleGroup<?>> factory) {
                ParticleRendererRegistry.register(type, factory);
            }
            *///?} else {
            @Override
            public <T extends BlockEntity> void registerBlockEntityRenderer(Supplier<BlockEntityType<T>> type,
                                                                            BlockEntityRendererProvider<T> provider) {
                BlockEntityRenderers.register(type.get(), provider);
            }
            //?}

            @Override
            public void destroyParticlesAsFullBlock(Supplier<? extends Block> block) {
                FULL_BLOCK_PARTICLES.add(block);
            }
        });
    }

    /** Runs the handler of a payload from the server on the client thread (Fabric calls receivers there) */
    private static <T extends CustomPacketPayload> void receive(FabricPlatform.Clientbound<T> payload) {
        ClientPlayNetworking.registerGlobalReceiver(payload.type(), (received, context) -> payload.handler().accept(received));
    }
}
