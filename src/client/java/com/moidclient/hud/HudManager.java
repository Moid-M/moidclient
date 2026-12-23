package com.moidclient.hud;

import com.moidclient.config.ConfigManager;
import com.moidclient.hud.biome.BiomeHud;
import com.moidclient.hud.clock.ClockHud;
import com.moidclient.hud.coords.CoordinatesHud;
import com.moidclient.hud.cps.CpsHud;
import com.moidclient.hud.fps.FpsHud;
import com.moidclient.hud.keystrokes.KeystrokesHud;
import com.moidclient.hud.ping.PingHud;
import com.moidclient.hud.server.ServerHud;
import com.moidclient.hud.session.SessionTimerHud;
import com.moidclient.hud.potions.PotionEffectsHud;
import com.moidclient.hud.armor.ArmorStatusHud;
import com.moidclient.hud.combo.ComboHud;
import com.moidclient.hud.memory.MemoryHud;
import com.moidclient.hud.reach.ReachHud;
import com.moidclient.hud.tps.TpsHud;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

/**
 * Central HUD registry - delegates to categorized HUDs under /hud/*.
 * Categories: /hud/ping, /hud/fps, /hud/cps, /visuals/fullbright, /customization etc.
 */
public final class HudManager {
    private static ConfigManager config;
    private static boolean initialized = false;

    private HudManager() {}

    public static void init(ConfigManager cfg) {
        if (initialized) return;
        initialized = true;
        config = cfg;
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "ping_hud"), HudRenderer.element((g, d) -> PingHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "fps_hud"), HudRenderer.element((g, d) -> FpsHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "tps_hud"), HudRenderer.element((g, d) -> TpsHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "cps_hud"), HudRenderer.element((g, d) -> CpsHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "keystrokes_hud"), HudRenderer.element((g, d) -> KeystrokesHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "coords_hud"), HudRenderer.element((g, d) -> CoordinatesHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "server_hud"), HudRenderer.element((g, d) -> ServerHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "clock_hud"), HudRenderer.element((g, d) -> ClockHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "biome_hud"), HudRenderer.element((g, d) -> BiomeHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "session_hud"), HudRenderer.element((g, d) -> SessionTimerHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "potions_hud"), HudRenderer.element((g, d) -> PotionEffectsHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "armor_hud"), HudRenderer.element((g, d) -> ArmorStatusHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "combo_hud"), HudRenderer.element((g, d) -> ComboHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "reach_hud"), HudRenderer.element((g, d) -> ReachHud.render(g, d, config)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moidclient", "memory_hud"), HudRenderer.element((g, d) -> MemoryHud.render(g, d, config)));
    }

    public static int getCurrentPing() { return PingHud.getCurrentPing(); }
    public static int getCurrentFps() { return FpsHud.getCurrentFps(); }
    public static double getCurrentTps() { return TpsHud.getCurrentTps(); }

    /** In-game text size in MC pixels, matching what renderers draw. */
    public static int[] measureText(String text, boolean background) {
        try {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            int pad = background ? 6 : 0;
            return new int[]{font.width(text) + pad, 9 + pad};
        } catch (Exception e) {
            int w = text != null ? text.length() * 6 : 60;
            return new int[]{w, 9};
        }
    }
}
