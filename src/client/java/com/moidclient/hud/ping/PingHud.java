package com.moidclient.hud.ping;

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

/**
 * Ping Display HUD - shows server latency.
 * Category: HUD
 */
public final class PingHud {
    private PingHud() {}

    public static ModuleDef definition() {
        return new ModuleDef("ping", "Ping Display", "Server latency in ms.", "hud", true, "signal", true,
            ModuleOption.list(
                ModuleOption.text("format", "Format", "Ping: {ping} ms"),
                ModuleOption.nullableColor("textColor", "Text color", "empty = auto by ping"),
                ModuleOption.bool("shadow", "Text shadow"),
                ModuleOption.scale(),
                ModuleOption.opacity()
            ));
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, ConfigManager config) {
        ConfigManager.ModuleConfig mod = HudRenderer.begin(config, "ping");
        if (mod == null) return;

        int ping = getPing();
        String fmt = mod.format != null && !mod.format.isEmpty() ? mod.format : "Ping: {ping} ms";
        String shown = ping < 0 ? "—" : String.valueOf(ping);
        String text = fmt.replace("{ping}", shown).replace("{value}", shown);

        // No (or corrupt) configured color -> auto bracket by ping value.
        HudRenderer.text(graphics, mod, text, HudRenderer.textColor(mod, colorForPing(ping, mod.opacity)));
    }

    public static int getCurrentPing() { return getPing(); }

    public static ModulePreview preview(ConfigManager config, LiveStats stats) {
        if (config == null) return null;
        ConfigManager.ModuleConfig mod = config.getModule("ping");
        if (mod == null) return null;
        int ping = stats != null ? stats.ping : 0;
        String fmt = mod.format != null && !mod.format.isEmpty() ? mod.format : "Ping: {ping} ms";
        String shown = ping < 0 ? "—" : String.valueOf(ping);
        String text = fmt.replace("{ping}", shown).replace("{value}", shown);
        int[] size = HudManager.measureText(text, mod.background);
        return new ModulePreview("ping", text, "text", size[0], size[1], false);
    }

    /**
     * Current latency, or -1 when unknown (no connection). Singleplayer
     * reports 0, which correctly lands in the green bracket below.
     */
    private static int getPing() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null) return -1;
            if (mc.player == null) return -1;
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info == null) return -1;
            return info.getLatency();
        } catch (Exception e) {
            return -1;
        }
    }

    private static int colorForPing(int ping, double opacity) {
        int alpha = (int) Math.round(Math.max(0, Math.min(1, opacity)) * 255);
        int rgb;
        if (ping < 0) rgb = 0x9CA3AF;
        else if (ping < 80) rgb = 0x10B981;
        else if (ping < 150) rgb = 0xF59E0B;
        else rgb = 0xEF4444;
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }
}
