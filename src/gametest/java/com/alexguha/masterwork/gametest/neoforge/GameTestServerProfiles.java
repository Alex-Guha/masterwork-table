/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.gametest.neoforge;

import com.alexguha.masterwork.MasterworkTable;
import java.io.File;
import java.lang.reflect.Field;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.players.GameProfileCache;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Vanilla's GameTest server has no player profile cache, which every real server has and Open Parties and Claims reads
 * as the server starts: give it an empty one first, so the claim tests can run with that mod (test scaffolding only).
 */
@EventBusSubscriber(modid = MasterworkTable.MODID)
public final class GameTestServerProfiles {
    private GameTestServerProfiles() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void aboutToStart(ServerAboutToStartEvent event) throws ReflectiveOperationException {
        MinecraftServer server = event.getServer();
        if (server instanceof GameTestServer && server.getProfileCache() == null) {
            Field field = MinecraftServer.class.getDeclaredField("services");
            field.setAccessible(true);
            Services services = (Services) field.get(server);
            GameProfileCache cache = new GameProfileCache(services.profileRepository(), new File("gametest-usercache.json"));
            field.set(server, new Services(services.sessionService(), services.servicesKeySet(), services.profileRepository(), cache));
        }
    }
}
