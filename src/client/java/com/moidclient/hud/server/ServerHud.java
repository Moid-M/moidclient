package com.moidclient.hud.server;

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
 * Server IP HUD - shows the current server address, or Singleplayer.
 * Category: HUD
 */
public final class ServerHud {
    private ServerHud() {}

    public static ModuleDef definition() {
        return new ModuleDef("server", "Server IP", "Current server address.", "hud", true, "server", true,
            ModuleOption.list(
                ModuleOption.text("format", "Format", "Server: {server}"),
                ModuleOption.nullableColor("textColor", "Text color", "empty = white"),
                ModuleOption.bool("shadow", "Text shadow"),
                ModuleOption.scale(),
                ModuleOption.opacity()
            ));
    }

    public static String currentAddress() {
        try {
            var mc = Minecraft.getInstance();
            var server = mc.getCurrentServer();
            if (server != null && server.ip != null && !server.ip.isEmpty()) return server.ip;
            var singleplayer = mc.getSingleplayerServer();
            if (singleplayer != null) return singleplayer.isPublished() ? "LAN World" : "Singleplayer";
            // Connected but neither a listed server nor integrated -> Realms.
            if (mc.getConnection() != null) return "Realms";
        } catch (Exception ignored) {}
        return "Singleplayer";
    }

    public static String formatText(ConfigManager.ModuleConfig mod, String address) {
        String fmt = mod.format != null && !mod.format.isEmpty() ? mod.format : "Server: {server}";
        return fmt.replace("{server}", address)
                .replace("{ip}", address)
                .replace("{value}", address);
    }

    public static ModulePreview preview(ConfigManager config, LiveStats stats) {
        if (config == null) return null;
        ConfigManager.ModuleConfig mod = config.getModule("server");
        if (mod == null) return null;
        String text = formatText(mod, currentAddress());
        int[] size = HudManager.measureText(text, mod.background);
        return new ModulePreview("server", text, "text", size[0], size[1], false);
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, ConfigManager config) {
        ConfigManager.ModuleConfig mod = HudRenderer.begin(config, "server");
        if (mod == null) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null && mc.getConnection() == null) return;
        String text = formatText(mod, currentAddress());
        HudRenderer.text(graphics, mod, text, HudRenderer.textColor(mod));
    }
}
