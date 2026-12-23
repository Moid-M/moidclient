package com.moidclient.hud;

import com.moidclient.config.ConfigManager;
import com.moidclient.util.ColorUtil;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

/**
 * Shared drawing pipeline for HUD modules.
 *
 * Every text HUD used to repeat the same ~40 lines: module gates, the
 * textColor -> legacy color -> white chain, scale/translate, the 3px-padded
 * background plate, text with shadow, push/pop. That copy-paste meant a fix
 * (padding, fallback color, gate order) had to land in 15 places. This is
 * the one place it lands now; a HUD's render() is just "build text, pick
 * color, hand it over".
 *
 * Multi-row HUDs (potions, armor, keystrokes) reuse the gates/colors/pose
 * helpers and keep their own row loops.
 */
public final class HudRenderer {
    /** Line height of the vanilla font - the plate is sized around it. */
    public static final int TEXT_H = 9;
    /** Plate padding around the text, in HUD pixels (matches HudManager.measureText). */
    public static final int PADDING = 3;

    private HudRenderer() {}

    /**
     * The gate every HUD shares: config present, module present and enabled,
     * HUD not hidden (F1 / cinematic zoom). Returns the module to render or
     * null when the HUD must stay off.
     */
    public static ConfigManager.ModuleConfig begin(ConfigManager config, String id) {
        if (config == null) return null;
        ConfigManager.ModuleConfig mod = config.getModule(id);
        if (mod == null || !mod.enabled) return null;
        if (HudCompat.isHudHidden(Minecraft.getInstance())) return null;
        return mod;
    }

    /**
     * Text color chain: explicit textColor, then the legacy color field, then
     * the given fallback. Unset *and* corrupt values land on the fallback, so
     * a bad config value can never make the HUD invisible.
     */
    public static int textColor(ConfigManager.ModuleConfig mod, int fallback) {
        if (mod.textColor != null && !mod.textColor.isEmpty()) {
            try { return ColorUtil.parseHex(mod.textColor, mod.opacity); } catch (Exception ignored) {}
        }
        if (mod.color != null && !mod.color.isEmpty()) {
            try { return ColorUtil.parseHex(mod.color, mod.opacity); } catch (Exception ignored) {}
        }
        return fallback;
    }

    /** White-with-opacity fallback, the common case. */
    public static int textColor(ConfigManager.ModuleConfig mod) {
        return textColor(mod, ColorUtil.parseHex("#FFFFFF", mod.opacity));
    }

    /** Plate color; a corrupt backgroundColor falls back to the default dark. */
    public static int backgroundColor(ConfigManager.ModuleConfig mod) {
        try {
            return ColorUtil.parseHex(mod.backgroundColor != null ? mod.backgroundColor : "#1A1B20", mod.backgroundOpacity);
        } catch (Exception e) {
            return ColorUtil.withOpacity(0x1A1B20, mod.backgroundOpacity);
        }
    }

    /**
     * Adapts a HUD draw body to this version's {@link HudElement} SAM.
     * In 26.4 the DeltaTracker argument moved off extractRenderState() into
     * the new default update() hook, so it is recovered from the extractor
     * there instead of being passed in.
     */
    //? if >=26.4 {
    /*public static HudElement element(HudDraw fn) {
        return graphics -> fn.render(graphics, graphics.deltaTracker());
    }
    *///?} else {
    public static HudElement element(HudDraw fn) {
        return (graphics, deltaTracker) -> fn.render(graphics, deltaTracker);
    }
    //?}

    /** A HUD's draw body: render(graphics, deltaTracker) - config is bound by the caller. */
    @FunctionalInterface
    public interface HudDraw {
        void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    }

    /**
     * Pushes the HUD transform (translate to the module's x,y + apply scale).
     * Caller must pop in a finally - see {@link #text} for the usual shape.
     */
    public static Matrix3x2fStack pushPose(GuiGraphicsExtractor graphics, ConfigManager.ModuleConfig mod) {
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(mod.x, mod.y);
        double scale = mod.scale <= 0 ? 1.0 : mod.scale;
        pose.scale((float) scale, (float) scale);
        return pose;
    }

    /** Background plate behind a content box of the given size (no-op when disabled). */
    public static void plate(GuiGraphicsExtractor graphics, ConfigManager.ModuleConfig mod, int contentW, int contentH) {
        if (!mod.background) return;
        graphics.fill(-PADDING, -PADDING, contentW + PADDING, contentH + PADDING, backgroundColor(mod));
    }

    /** Draws one text HUD line with plate and scale - the common case. */
    public static void text(GuiGraphicsExtractor graphics, ConfigManager.ModuleConfig mod, String text, int color) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) return;
        var font = mc.font;
        int textW = font.width(text);
        Matrix3x2fStack pose = pushPose(graphics, mod);
        try {
            plate(graphics, mod, textW, TEXT_H);
            graphics.text(font, text, 0, 0, color, mod.shadow);
        } finally {
            pose.popMatrix();
        }
    }
}
