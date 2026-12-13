package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedConfigData;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.Minecraft;

/** Shared state & math for Tavern slightly_tipsy roll and warm-amber vignette. */
public final class TipsyState {
    private static float vignetteIntensity = 0.0f;

    private TipsyState() { }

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

    public static float currentVignetteAlpha(float partialTick) {
        if (vignetteIntensity <= 0.001f) {
            return 0.0f;
        }
        EnhancedConfigData config = EnhancedConfig.get();
        if (!config.tipsyVignetteEnabled || config.tipsyVignetteStrength <= 0.0f) {
            return 0.0f;
        }
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return 0.0f;
        }
        double t = player.tickCount + (double) partialTick;
        float alpha = EnhancedMath.tipsyVignetteAlpha(vignetteIntensity, config.tipsyVignetteStrength, t);
        return alpha <= 0.002f ? 0.0f : alpha;
    }
}
