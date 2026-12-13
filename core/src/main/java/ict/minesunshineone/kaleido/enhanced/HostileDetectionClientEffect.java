package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * WorldLiquor Hostile Detection (冥视, ict_kaleidoscope:hostile_detection/self_v1):
 * Client-side isCurrentlyGlowing on all hostile Enemy mobs within 32 blocks.
 */
public final class HostileDetectionClientEffect {
    private static final double RANGE_SQR = 32.0 * 32.0;

    private HostileDetectionClientEffect() { }

    public static boolean shouldGlow(Entity entity) {
        if (!(entity instanceof Mob) || !(entity instanceof Enemy)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || entity.level() != mc.level) {
            return false;
        }
        return UnifiedTrackedEffect.HOSTILE_DETECTION.active(player)
                && entity.distanceToSqr(player) <= RANGE_SQR;
    }
}
