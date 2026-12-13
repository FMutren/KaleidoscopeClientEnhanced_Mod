package ict.minesunshineone.kaleido.enhanced.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import ict.minesunshineone.kaleido.enhanced.DreamClientPrediction;
import ict.minesunshineone.kaleido.enhanced.FlatulenceClientEffect;
import ict.minesunshineone.kaleido.enhanced.GhostClientEffect;
import ict.minesunshineone.kaleido.enhanced.MultiJumpClientPrediction;
import ict.minesunshineone.kaleido.enhanced.ReverseGravityClientPrediction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerEnhancedMixin {
    @ModifyExpressionValue(method = "shouldStopSwimSprinting", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isInWater()Z"))
    private boolean kaleido$dreamSwimSprintGate(boolean original) {
        return original || DreamClientPrediction.predicts((LocalPlayer) (Object) this);
    }

    @Inject(method = "applyInput", at = @At("RETURN"))
    private void kaleido$predictInput(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        boolean reversed = ReverseGravityClientPrediction.active(self);
        if (reversed) {
            self.xxa = -self.xxa;
        }
        if (MultiJumpClientPrediction.tryJump(self, reversed)) {
            self.jumpFromGround();
            self.fallDistance = 0;
        }
        FlatulenceClientEffect.tickInput(self);
    }

    @ModifyArg(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 kaleido$reverseFlyingInput(Vec3 desired) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (!ReverseGravityClientPrediction.active(self)) {
            return desired;
        }
        return desired.add(0.0, -2.0 * (desired.y - self.getDeltaMovement().y), 0.0);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void kaleido$ghostWallClimb(CallbackInfo ci) {
        GhostClientEffect.applyWallClimb((LocalPlayer) (Object) this);
    }
}
