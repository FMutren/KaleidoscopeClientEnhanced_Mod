package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ReverseGravityClientPrediction {
    private ReverseGravityClientPrediction() { }

    public static boolean active(Entity entity) {
        return entity instanceof Player && UnifiedTrackedEffect.REVERSE_GRAVITY.active(entity);
    }

    public static float cameraRoll() {
        return active(Minecraft.getInstance().player) ? EnhancedMath.REVERSE_GRAVITY_CAMERA_ROLL : 0.0F;
    }

    public static Vec3 offsetEye(Entity entity, Vec3 position) {
        return position.add(0.0, entity.getBbHeight() - 2.0 * entity.getEyeHeight(), 0.0);
    }
}
