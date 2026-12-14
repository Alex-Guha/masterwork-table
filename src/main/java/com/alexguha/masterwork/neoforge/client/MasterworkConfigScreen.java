/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.neoforge.client;

import com.alexguha.masterwork.neoforge.NeoForgeConfig;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;

/**
 * NeoForge's config screen for {@code masterwork-common.toml}, behind the Config button of our Mods list entry. The
 * options recipes read when they load wait for the next {@code /reload} or world load: the lang file marks them with a
 * gold {@code *} and says so in their tooltips, a line under the options explains the mark, and closing the screen in a
 * world after changing one shows a toast. On a server that isn't this game's own, the file edited here is not the one
 * the server reads, and the toast says that instead.
 */
public final class MasterworkConfigScreen {
    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId(8000L);

    private MasterworkConfigScreen() {
    }

    public static Screen create(ModContainer mod, Screen parent) {
        return new ConfigurationScreen(mod, parent, Section::new);
    }

    /** The file's top section: its options, the line explaining the gold mark, and the toast when it closes */
    private static class Section extends ConfigurationScreen.ConfigurationSectionScreen {
        private final Map<String, Object> before = NeoForgeConfig.onReloadValues();

        Section(ConfigurationScreen parent, ModConfig.Type type, ModConfig config, Component title) {
            super(parent, type, config, title);
        }

        @Override
        protected ConfigurationScreen.ConfigurationSectionScreen rebuild() {
            super.rebuild();
            if (list != null) {
                //? if >=1.21.11 {
                /*list.addSmall(new StringWidget(310, 20,
                    Component.translatable("masterwork.configuration.on_reload").withStyle(ChatFormatting.GOLD), font), null);
                *///?} else {
                list.addSmall(new StringWidget(310, 20,
                    Component.translatable("masterwork.configuration.on_reload").withStyle(ChatFormatting.GOLD), font)
                    .alignLeft(), null);
                //?}
            }
            return this;
        }

        @Override
        public void onClose() {
            super.onClose();   // saves the file; the values themselves changed as they were edited
            if (minecraft != null && minecraft.level != null && !NeoForgeConfig.onReloadValues().equals(before)) {
                String key = minecraft.isLocalServer()
                    ? "masterwork.configuration.on_reload.toast" : "masterwork.configuration.remote.toast";
                //? if >=26.1 {
                /*SystemToast.add(minecraft.gui.toastManager(), TOAST,
                    Component.translatable("masterwork.configuration.title"), Component.translatable(key));
                *///?} else if >=1.21.11 {
                /*minecraft.getToastManager().addToast(SystemToast.multiline(minecraft, TOAST,
                    Component.translatable("masterwork.configuration.title"), Component.translatable(key)));
                *///?} else {
                minecraft.getToasts().addToast(SystemToast.multiline(minecraft, TOAST,
                    Component.translatable("masterwork.configuration.title"), Component.translatable(key)));
                //?}
            }
        }
    }
}
