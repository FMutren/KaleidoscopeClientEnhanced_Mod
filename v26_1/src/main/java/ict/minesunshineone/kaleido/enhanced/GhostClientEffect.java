package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Nether Ghost (怨魂, ict_kaleidoscope:ghost_prediction/self_v1):
 * Client wall-climbing velocity prediction: horizontalCollision && !shift -> vy = 0.2,
 * clamp vx/vz to [-0.15, 0.15], fallDistance = 0.
 */
public final class GhostClientEffect {
    private GhostClientEffect() { }

    public static void applyWallClimb(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != player || !UnifiedTrackedEffect.GHOST_SELF.active(player)) {
            return;
        }
        if (player.horizontalCollision && !player.isShiftKeyDown()) {
            Vec3 motion = player.getDeltaMovement();
            double vx = Mth.clamp(motion.x, -0.15, 0.15);
            double vz = Mth.clamp(motion.z, -0.15, 0.15);
            player.setDeltaMovement(vx, 0.2, vz);
            player.fallDistance = 0.0f;
        }
    }
}
