package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.GrassStealthRenderState;
import ict.minesunshineone.kaleido.enhanced.ReverseGravityClientPrediction;
import ict.minesunshineone.kaleido.enhanced.ReverseGravityRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("RETURN"))
    private void kaleido$extractReversedModel(LivingEntity actor, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((ReverseGravityRenderState) state).kaleido$reverseGravity(ReverseGravityClientPrediction.active(actor));
    }

    @Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void kaleido$skipHiddenAvatar(LivingEntityRenderState state, PoseStack pose, MultiBufferSource buffer,
                                          int packedLight, CallbackInfo ci) {
        if (state instanceof GrassStealthRenderState hidden && hidden.kaleido$grassHidden()) {
            ci.cancel();
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void kaleido$renderReversedModel(LivingEntityRenderState state, PoseStack pose, MultiBufferSource buffer,
                                             int packedLight, CallbackInfo ci) {
        if (!((ReverseGravityRenderState) state).kaleido$reverseGravity()) {
            return;
        }
        pose.scale(1.0F, -1.0F, 1.0F);
        pose.translate(0.0, -state.boundingBoxHeight, 0.0);
    }
}
