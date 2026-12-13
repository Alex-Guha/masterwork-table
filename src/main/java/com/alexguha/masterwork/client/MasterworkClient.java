/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.menu.MasterworkMenu;
import com.alexguha.masterwork.menu.MasterworkMenus;
import com.alexguha.masterwork.network.DrawIn;
import com.alexguha.masterwork.network.GridState;
import com.alexguha.masterwork.network.LockedRecipes;
import com.alexguha.masterwork.network.RecipeList;
import com.alexguha.masterwork.network.TableState;
import com.alexguha.masterwork.platform.ClientHooks;
import com.alexguha.masterwork.platform.ClientPlatform;
import net.minecraft.client.Minecraft;

/** The client's side of the mod, loader-independent: a loader's client entry point calls {@link #init} at startup */
public final class MasterworkClient {
    private static ClientPlatform platform;

    private MasterworkClient() {
    }

    public static ClientPlatform platform() {
        return platform;
    }

    public static void init(ClientPlatform platform) {
        MasterworkClient.platform = platform;
        platform.registerScreen(MasterworkMenus.TABLE, MasterworkScreen::new);
        platform.registerBlockEntityRenderer(MasterworkBlocks.TABLE_ENTITY, MasterworkTableRenderer::new);
        platform.destroyParticlesAsFullBlock(MasterworkBlocks.TABLE);
        //? if >=1.21.11 {
        /*platform.registerParticleGroup(DrawInParticleGroup.TYPE, DrawInParticleGroup::new);
        *///?}
        MasterworkTable.setClientHooks(new ClientHooks() {
            @Override
            public void recipesReceived(RecipeList recipes) {
                ClientRecipes.set(recipes.recipes());
            }

            @Override
            public void lockedReceived(LockedRecipes locked) {
                ClientRecipes.setLocked(locked.locked());
            }

            @Override
            public void tableStateReceived(TableState state) {
                if (Minecraft.getInstance().player != null
                        && Minecraft.getInstance().player.containerMenu instanceof MasterworkMenu menu) {
                    menu.setState(state);
                }
            }

            @Override
            public void drawInReceived(DrawIn drawIn) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.level != null) {
                    minecraft.particleEngine.add(new DrawInParticle(minecraft.level, drawIn));
                    ClientDrawIns.started(minecraft.level, drawIn);
                }
            }

            @Override
            public void gridStateReceived(GridState state) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.level != null
                        && minecraft.level.getBlockEntity(state.table()) instanceof MasterworkTableBlockEntity table) {
                    table.setReadyCells(state.readyCells());
                }
            }
        });
    }
}
