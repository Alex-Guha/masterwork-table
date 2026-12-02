/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.client;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.client.MasterworkClient;
import com.alexguha.masterwork.platform.ClientPlatform;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The NeoForge client entry point: loaded on clients only, after the common one */
@Mod(value = MasterworkTable.MODID, dist = Dist.CLIENT)
public final class MasterworkNeoForgeClient {
    public MasterworkNeoForgeClient(IEventBus modEventBus) {
        MasterworkClient.init(new ClientPlatform() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void registerScreen(
                    Supplier<MenuType<M>> type, MenuScreens.ScreenConstructor<M, S> screen) {
                modEventBus.addListener(RegisterMenuScreensEvent.class, event -> event.register(type.get(), screen));
            }
        });
    }
}
