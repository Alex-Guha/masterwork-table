/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork;

import com.alexguha.masterwork.platform.Ids;
import com.alexguha.masterwork.advancement.MasterworkTriggers;
import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.command.MasterworkCommand;
import com.alexguha.masterwork.menu.MasterworkMenus;
import com.alexguha.masterwork.network.MasterworkNetwork;
import com.alexguha.masterwork.platform.ClientHooks;
import com.alexguha.masterwork.platform.Platform;
import com.alexguha.masterwork.recipe.Exclusivity;
import com.alexguha.masterwork.recipe.RecipesLoaded;
import com.alexguha.masterwork.recipe.MasterworkRecipes;
import net.minecraft.resources.ResourceLocation;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * The mod's loader-independent entry point. Code in this package and below (outside the loader packages such as
 * {@code neoforge}) uses only Minecraft's own classes, so every node compiles it; a loader's entry point calls
 * {@link #init} once at startup.
 */
public final class MasterworkTable {
    public static final String MODID = "masterwork";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static Platform platform;
    private static ClientHooks clientHooks = ClientHooks.NONE;

    private MasterworkTable() {
    }

    /** {@code masterwork:<path>} */
    public static ResourceLocation id(String path) {
        return Ids.of(MODID, path);
    }

    /** The loader's side of the platform layer, for common code that runs after startup */
    public static Platform platform() {
        return platform;
    }

    /** What the client does with the server's payloads; does nothing on a dedicated server */
    public static ClientHooks clientHooks() {
        return clientHooks;
    }

    /** Called by the client's entry point at startup */
    public static void setClientHooks(ClientHooks hooks) {
        clientHooks = hooks;
    }

    /**
     * @param version the jar's version; @param sourceTree the git tree it was built from (the build files);
     * @param platform the loader's side of the platform layer
     */
    public static void init(String version, Object sourceTree, Platform platform) {
        // which build this is: the version and the git tree of the source it was built from
        LOGGER.info("{} {}, source tree {}", MODID, version, sourceTree);
        MasterworkTable.platform = platform;
        MasterworkBlocks.register(platform);
        MasterworkRecipes.register(platform);
        MasterworkTriggers.register(platform);
        RecipesLoaded.listen((recipes, registries) -> Exclusivity.applyEarly(recipes, registries, platform.config().exclusiveMode()));
        MasterworkMenus.register(platform);
        MasterworkNetwork.register(platform);
        platform.registerCommands(MasterworkCommand::register);
    }
}
