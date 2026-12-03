/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.platform;

import com.alexguha.masterwork.client.BlockParticles;
import java.util.function.Supplier;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.phys.Vec3;

/** What the client's common code needs from the mod loader; the loader's client entry point implements it */
public interface ClientPlatform {
    /** Opens {@code screen} for menus of {@code type}, once the menu type is registered */
    <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(
        Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen);

    /** Draws block entities of {@code type} with the renderer {@code provider} makes, once the type is registered */
    <T extends BlockEntity> void registerBlockEntityRenderer(Supplier<BlockEntityType<T>> type,
                                                             BlockEntityRendererProvider<T> provider);

    /** Breaking {@code block} spawns a full block's particles, whatever its shape ({@link BlockParticles}) */
    void destroyParticlesAsFullBlock(Supplier<? extends Block> block);

    /**
     * Where a point of the level is seen this frame: the point itself, except on a moving ship (Sable), whose blocks
     * sit far from where players see them
     */
    default Vec3 seenAt(Vec3 pos, float partialTick) {
        return pos;
    }
}
