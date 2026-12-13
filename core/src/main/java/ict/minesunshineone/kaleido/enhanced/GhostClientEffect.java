package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Nether Ghost (ict_kaleidoscope:ghost_prediction/self_v1):
 * Client wall-climbing velocity prediction: horizontalCollision && !shift -> vy = 0.2,
 * clamp vx/vz to [-0.15, 0.15], fallDistance = 0.
 */
public final class GhostClientEffect {
    private GhostClientEffect() { }

    public static void applyWallClimb(LocalPlayer player) {
        if (player == null || Minecraft.getInstance().player != player) {
            return;
        }
        if (!UnifiedTrackedEffect.GHOST_SELF.active(player)) {
            return;
        }
        if (player.horizontalCollision && !player.isShiftKeyDown() && !player.getAbilities().flying) {
            Vec3 vel = player.getDeltaMovement();
            double vx = Mth.clamp(vel.x, -0.15, 0.15);
            double vz = Mth.clamp(vel.z, -0.15, 0.15);
            player.setDeltaMovement(vx, 0.2, vz);
            player.fallDistance = 0;
        }
    }
}
