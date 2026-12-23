package com.moidclient.hud.reach;

import com.moidclient.config.ConfigManager;
import com.moidclient.hud.HudManager;
import com.moidclient.hud.HudRenderer;
import com.moidclient.hud.combat.CombatTracker;
import com.moidclient.module.LiveStats;
import com.moidclient.module.ModuleDef;
import com.moidclient.module.ModuleOption;
import com.moidclient.module.ModulePreview;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;

import java.util.Locale;

/**
 * Reach Display HUD - distance of the last attack (eye to hit point).
 * Category: HUD
 */
public final class ReachHud {
    private ReachHud() {}

    public static ModuleDef definition() {
        return new ModuleDef("reachDisplay", "Reach Display", "Distance of your last attack.", "hud", true, "target", true,
            ModuleOption.list(
                ModuleOption.text("format", "Format", "Reach: {value}"),
                ModuleOption.nullableColor("textColor", "Text color", "empty = white"),
                ModuleOption.bool("shadow", "Text shadow"),
                ModuleOption.scale(),
                ModuleOption.opacity()
            ));
    }

    public static String formatReach(double reach) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0.0, reach));
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, ConfigManager config) {
        ConfigManager.ModuleConfig mod = HudRenderer.begin(config, "reachDisplay");
        if (mod == null) return;

        String text = formatText(mod, CombatTracker.getLastReach());
        HudRenderer.text(graphics, mod, text, HudRenderer.textColor(mod));
    }

    public static String formatText(ConfigManager.ModuleConfig mod, double reach) {
        String fmt = mod.format != null && !mod.format.isEmpty() ? mod.format : "Reach: {value}";
        return fmt.replace("{reach}", formatReach(reach))
                .replace("{value}", formatReach(reach));
    }

    public static ModulePreview preview(ConfigManager config, LiveStats stats) {
        if (config == null) return null;
        ConfigManager.ModuleConfig mod = config.getModule("reachDisplay");
        if (mod == null) return null;
        // Sample fallback so the editor shows something placeable pre-attack.
        double reach = CombatTracker.getLastReach();
        if (reach <= 0) reach = 3.2;
        String text = formatText(mod, reach);
        int[] size = HudManager.measureText(text, mod.background);
        return new ModulePreview("reachDisplay", text, "text", size[0], size[1], false);
    }
}
