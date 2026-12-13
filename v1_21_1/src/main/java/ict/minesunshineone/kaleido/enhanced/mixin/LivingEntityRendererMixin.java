package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.GrassClientPrediction;
import ict.minesunshineone.kaleido.enhanced.ReverseGravityClientPrediction;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void kaleido$skipHiddenAvatar(LivingEntity entity, float entityYaw, float partialTicks, PoseStack pose,
                                          MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (GrassClientPrediction.hidden(entity)) {
            ci.cancel();
        }
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void kaleido$submitReversedModel(LivingEntity entity, float entityYaw, float partialTicks, PoseStack pose,
                                             MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (!ReverseGravityClientPrediction.active(entity)) {
            return;
        }
        pose.scale(1F, -1F, 1F);
        pose.translate(0.0, -entity.getBbHeight(), 0.0);
    }
}
