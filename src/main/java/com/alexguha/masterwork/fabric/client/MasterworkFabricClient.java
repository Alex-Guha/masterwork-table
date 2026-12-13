/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.fabric.client;

import com.alexguha.masterwork.client.MasterworkClient;
import com.alexguha.masterwork.client.compat.SableShips;
import com.alexguha.masterwork.fabric.FabricPlatform;
import com.alexguha.masterwork.fabric.MasterworkFabric;
import com.alexguha.masterwork.platform.ClientPlatform;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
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
import net.minecraft.world.phys.Vec3;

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
        boolean ships = FabricLoader.getInstance().isModLoaded("sablecompanion");
        MasterworkClient.init(new ClientPlatform() {
            @Override
            public Vec3 seenAt(Vec3 pos, float partialTick) {
                return ships ? SableShips.seenAt(pos, partialTick) : pos;
            }

            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(
                    Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
                MenuScreens.register(type.get(), screen);
            }

            @Override
            public <T extends BlockEntity> void registerBlockEntityRenderer(Supplier<BlockEntityType<T>> type,
                                                                            BlockEntityRendererProvider<T> provider) {
                BlockEntityRenderers.register(type.get(), provider);
            }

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
