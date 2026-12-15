/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.MasterworkTable;
import com.alexguha.masterwork.config.MasterworkConfig;
import com.alexguha.masterwork.config.MasterworkConfig.ExclusiveMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The config screen on the loaders without one of their own (Fabric, through Mod Menu; Forge's Config button): the
 * same options, names and tooltips as NeoForge's ({@code neoforge.client.MasterworkConfigScreen}), saved when it
 * closes. The options recipes read when they load wait for the next {@code /reload} or world load: their names carry
 * a gold {@code *}, a line under them says why, and closing the screen in a world after changing one shows a toast (on
 * a server that isn't this game's own, a toast saying the server keeps its own file).
 */
public final class ConfigScreen extends Screen {
    private static final int WIDTH = 200;
    private static final int ROW = 24;
    private static final int MIN_RADIUS = 1;
    private static final int MAX_RADIUS = 16;

    private final Screen parent;
    private final MasterworkConfig config;
    private ExclusiveMode exclusiveMode;
    private int maxRadius;
    private final Map<String, Boolean> conversions = new LinkedHashMap<>();
    /** The values that wait for a reload, as the screen opened: a toast on closing if any changed */
    private final Map<String, Object> before;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("masterwork.configuration.title"));
        this.parent = parent;
        this.config = MasterworkTable.platform().config();
        this.exclusiveMode = config.exclusiveMode();
        this.maxRadius = config.maxRadius();
        for (String name : MasterworkConfig.CONVERSIONS) {
            conversions.put(name, config.conversion(name));
        }
        this.before = onReloadValues();
    }

    private Map<String, Object> onReloadValues() {
        Map<String, Object> values = new LinkedHashMap<>(conversions);
        values.put("exclusive_mode", exclusiveMode);
        return values;
    }

    private static Component option(String key) {
        return Component.translatable("masterwork.configuration." + key);
    }

    private static Tooltip tooltip(String key) {
        return Tooltip.create(Component.translatable("masterwork.configuration." + key + ".tooltip"));
    }

    @Override
    protected void init() {
        int x = (width - WIDTH) / 2;
        int y = 32;
        addRenderableWidget(new StringWidget((width - font.width(title)) / 2, 12, font.width(title), 9, title, font));

        //? if >=1.21.11 {
        /*CycleButton.Builder<ExclusiveMode> modes = CycleButton.builder(ConfigScreen::modeName, exclusiveMode);
        *///?} else {
        CycleButton.Builder<ExclusiveMode> modes = CycleButton.<ExclusiveMode>builder(ConfigScreen::modeName)
            .withInitialValue(exclusiveMode);
        //?}
        CycleButton<ExclusiveMode> mode = modes.withValues(ExclusiveMode.values())
            .create(x, y, WIDTH, 20, option("exclusive_mode"), (button, value) -> exclusiveMode = value);
        mode.setTooltip(tooltip("exclusive_mode"));
        addRenderableWidget(mode);
        y += ROW;

        RadiusSlider radius = new RadiusSlider(x, y, (maxRadius - MIN_RADIUS) / (double) (MAX_RADIUS - MIN_RADIUS));
        radius.setTooltip(tooltip("max_radius"));
        addRenderableWidget(radius);
        y += ROW + 6;

        Component heading = option("conversions");
        StringWidget conversionsLine = new StringWidget(x, y, font.width(heading), 9, heading, font);
        conversionsLine.setTooltip(tooltip("conversions"));
        addRenderableWidget(conversionsLine);
        y += 13;
        for (String name : MasterworkConfig.CONVERSIONS) {
            //? if <1.21 {
            /*if (name.equals("mace")) {
                continue;   // 1.20.1 has no mace: its switch does nothing
            }
            *///?}
            CycleButton<Boolean> toggle = CycleButton.onOffBuilder(conversions.get(name))
                .create(x, y, WIDTH, 20, option(name), (button, value) -> conversions.put(name, value));
            toggle.setTooltip(tooltip(name));
            addRenderableWidget(toggle);
            y += ROW;
        }

        Component onReload = option("on_reload").copy().withStyle(ChatFormatting.GOLD);
        addRenderableWidget(new StringWidget((width - font.width(onReload)) / 2, y + 4, font.width(onReload), 9,
            onReload, font));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds((width - WIDTH) / 2, height - 27, WIDTH, 20).build());
    }

    private static Component modeName(ExclusiveMode mode) {
        return option("exclusive_mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    //? if <1.21 {
    /*@Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);   // later versions' Screen draws it itself
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    *///?}

    @Override
    public void onClose() {
        config.set(exclusiveMode, maxRadius, conversions);
        if (minecraft != null) {
            if (minecraft.level != null && !onReloadValues().equals(before)) {
                toast(minecraft.isLocalServer() ? "on_reload.toast" : "remote.toast");
            }
            //? if >=26.1 {
            /*minecraft.gui.setScreen(parent);
            *///?} else {
            minecraft.setScreen(parent);
            //?}
        }
    }

    private void toast(String key) {
        Component title = option("title");
        Component message = option(key);
        //? if >=26.1 {
        /*SystemToast.add(minecraft.gui.toastManager(), new SystemToast.SystemToastId(8000L), title, message);
        *///?} else if >=1.21.11 {
        /*minecraft.getToastManager().addToast(SystemToast.multiline(minecraft, new SystemToast.SystemToastId(8000L),
            title, message));
        *///?} else if >=1.21 {
        minecraft.getToasts().addToast(SystemToast.multiline(minecraft, new SystemToast.SystemToastId(8000L),
            title, message));
        //?} else {
        /*minecraft.getToasts().addToast(SystemToast.multiline(minecraft,
            SystemToast.SystemToastIds.PERIODIC_NOTIFICATION, title, message));
        *///?}
    }

    /**
     * The radius slider. A named class rather than an anonymous one: javac names an anonymous class's constructor
     * parameters after its superclass constructor's, and a Minecraft jar without parameter names (ModDevGradle's binary
     * pipeline, which it uses in CI) gives them all the same name, which fails to compile.
     */
    private final class RadiusSlider extends AbstractSliderButton {
        RadiusSlider(int x, int y, double value) {
            super(x, y, WIDTH, 20, Component.empty(), value);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("options.generic_value", option("max_radius"), maxRadius));
        }

        @Override
        protected void applyValue() {
            maxRadius = MIN_RADIUS + (int) Math.round(value * (MAX_RADIUS - MIN_RADIUS));
        }
    }
}
