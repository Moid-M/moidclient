package com.moidclient.hud.clock;

import com.moidclient.config.ConfigManager;
import com.moidclient.hud.HudManager;
import com.moidclient.hud.HudRenderer;
import com.moidclient.module.LiveStats;
import com.moidclient.module.ModuleDef;
import com.moidclient.module.ModuleOption;
import com.moidclient.module.ModulePreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Clock HUD - real-world time plus the current world day.
 * Category: HUD
 */
public final class ClockHud {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private ClockHud() {}

    public static ModuleDef definition() {
        return new ModuleDef("clock", "Clock", "Real time and current world day.", "hud", true, "clock", true,
            ModuleOption.list(
                ModuleOption.text("format", "Format", "{time} | Day {day}"),
                ModuleOption.nullableColor("textColor", "Text color", "empty = white"),
                ModuleOption.bool("shadow", "Text shadow"),
                ModuleOption.scale(),
                ModuleOption.opacity()
            ));
    }

    public static String currentTime() {
        try {
            return LocalTime.now().format(TIME_FORMAT);
        } catch (Exception e) {
            return "--:--";
        }
    }

    public static int currentDay() {
        try {
            var level = Minecraft.getInstance().level;
            if (level == null) return 1;
            return (int) (level.getLevelData().getGameTime() / 24000L) + 1;
        } catch (Exception e) {
            return 1;
        }
    }

    public static String formatText(ConfigManager.ModuleConfig mod, String time, int day) {
        String fmt = mod.format != null && !mod.format.isEmpty() ? mod.format : "{time} | Day {day}";
        return fmt.replace("{time}", time)
                .replace("{day}", String.valueOf(day))
                .replace("{value}", time);
    }

    public static ModulePreview preview(ConfigManager config, LiveStats stats) {
        if (config == null) return null;
        ConfigManager.ModuleConfig mod = config.getModule("clock");
        if (mod == null) return null;
        String text = formatText(mod, currentTime(), currentDay());
        int[] size = HudManager.measureText(text, mod.background);
        return new ModulePreview("clock", text, "text", size[0], size[1], false);
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, ConfigManager config) {
        ConfigManager.ModuleConfig mod = HudRenderer.begin(config, "clock");
        if (mod == null) return;

        String text = formatText(mod, currentTime(), currentDay());
        HudRenderer.text(graphics, mod, text, HudRenderer.textColor(mod));
    }
}
