package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedConfigData;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Tavern slightly_tipsy (微醺):
 * 1) Exact upstream 3-sine camera Z-roll scaled by config.tipsyRollMultiplier.
 * 2) Smooth, gentle warm-amber screen-edge radial vignette when config.tipsyVignetteEnabled is true.
 */
public final class TipsyClientPrediction {
    private static float vignetteIntensity = 0.0f;

    private TipsyClientPrediction() { }

    public static boolean isActive() {
        var player = Minecraft.getInstance().player;
        return player != null && UnifiedTrackedEffect.TIPSY.active(player);
    }

    public static float roll(float partialTick) {
        var player = Minecraft.getInstance().player;
        if (player == null || !UnifiedTrackedEffect.TIPSY.active(player)) {
            return 0.0f;
        }
        float multiplier = EnhancedConfig.get().tipsyRollMultiplier;
        if (multiplier == 0.0f) {
            return 0.0f;
        }
        return EnhancedMath.tipsyRoll(player.tickCount + (double) partialTick, multiplier);
    }

    public static void tick() {
        EnhancedConfigData config = EnhancedConfig.get();
        boolean want = config.tipsyVignetteEnabled && config.tipsyVignetteStrength > 0.0f && isActive();
        // ~1.5s smooth fade-in / fade-out (30 ticks)
        float step = 1.0f / 30.0f;
        if (want) {
            vignetteIntensity = Math.min(1.0f, vignetteIntensity + step);
        } else {
            vignetteIntensity = Math.max(0.0f, vignetteIntensity - step);
        }
    }

    public static void reset() {
        vignetteIntensity = 0.0f;
    }

    public static void extractVignette(GuiGraphicsExtractor graphics, float partialTick) {
        if (vignetteIntensity <= 0.001f) {
            return;
        }
        EnhancedConfigData config = EnhancedConfig.get();
        if (!config.tipsyVignetteEnabled || config.tipsyVignetteStrength <= 0.0f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) {
            return;
        }
        double t = player.tickCount + (double) partialTick;
        float alpha = EnhancedMath.tipsyVignetteAlpha(vignetteIntensity, config.tipsyVignetteStrength, t);
        if (alpha <= 0.002f) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        // Warm amber radial vignette around edges using vanilla vignette texture (if GUI_TEXTURED alpha blends nicely)
        // Note: vanilla vignette.png is black-on-white for subtractive blending, so we draw soft layered edge gradients
        // in warm amber (0xFFB85C) that never darken the center or obstruct any HUD!
        int r = 255;
        int g = 184;
        int b = 92;
        int bands = 10;
        int maxEdgeX = Math.max(18, w / 6);
        int maxEdgeY = Math.max(14, h / 6);
        for (int i = 0; i < bands; i++) {
            float frac = 1.0f - (i / (float) bands);
            float bandAlpha = alpha * frac * frac * 0.28f;
            int a = Mth.clamp(Math.round(bandAlpha * 255.0f), 0, 255);
            if (a <= 0) {
                continue;
            }
            int color = ARGB.color(a, r, g, b);
            int dx0 = (i * maxEdgeX) / bands;
            int dx1 = ((i + 1) * maxEdgeX) / bands;
            int dy0 = (i * maxEdgeY) / bands;
            int dy1 = ((i + 1) * maxEdgeY) / bands;
            // Top & bottom strips
            graphics.fill(dx0, dy0, w - dx0, dy1, color);
            graphics.fill(dx0, h - dy1, w - dx0, h - dy0, color);
            // Left & right strips (between top and bottom to avoid corner double-overdraw)
            graphics.fill(dx0, dy1, dx1, h - dy1, color);
            graphics.fill(w - dx1, dy1, w - dx0, h - dy1, color);
        }
    }
}
