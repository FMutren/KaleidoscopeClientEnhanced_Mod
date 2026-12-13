package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.ReverseGravityClientPrediction;
import ict.minesunshineone.kaleido.enhanced.TipsyClientPrediction;
import ict.minesunshineone.kaleido.enhanced.TrashCanClientEffect;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow @Final private static Vector3f UP;
    @Shadow @Final private static Vector3f LEFT;
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow private float yRot;

    @Shadow public abstract Entity getEntity();
    @Shadow public abstract Vec3 getPosition();
    @Shadow protected abstract void setPosition(Vec3 value);
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("RETURN"))
    private void kaleido$cameraEffects(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                       float partialTick, CallbackInfo ci) {
        if (TrashCanClientEffect.isLocalFirstPersonSeated()) {
            this.setRotation(this.yRot, 0.0f);
        }

        Entity target = this.getEntity();
        if (ReverseGravityClientPrediction.active(target)) {
            this.setPosition(ReverseGravityClientPrediction.offsetEye(target, this.getPosition()));
        }

        float degrees = TipsyClientPrediction.roll(partialTick) + ReverseGravityClientPrediction.cameraRoll();
        if (degrees == 0.0f) {
            return;
        }
        this.rotation.rotateZ(-degrees * ((float) Math.PI / 180f));
        UP.rotate(this.rotation, this.up);
        LEFT.rotate(this.rotation, this.left);
    }
}
