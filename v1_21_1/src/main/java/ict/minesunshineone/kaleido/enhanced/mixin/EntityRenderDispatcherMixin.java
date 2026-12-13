package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ict.minesunshineone.kaleido.enhanced.OhhYeYeClientEffect;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            shift = At.Shift.BEFORE))
    private <E extends Entity> void kaleido$pushOhhYeYePose(E entity, double x, double y, double z, float rotationYaw,
                                                            float partialTick, PoseStack pose, MultiBufferSource buffer,
                                                            int packedLight, CallbackInfo ci) {
        if (OhhYeYeClientEffect.isAffected(entity) && entity.level() != null) {
            pose.pushPose();
            double time = (double) entity.level().getGameTime() + partialTick;
            EnhancedMath.OhhYeYePose oyy = EnhancedMath.ohhYeYeTransform(time, entity.getBbHeight());
            pose.translate(0.0F, oyy.halfHeight(), 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(oyy.yawDegrees()));
            pose.translate(0.0F, -oyy.halfHeight(), 0.0F);
            pose.scale(oyy.scaleXZ(), oyy.scaleY(), oyy.scaleXZ());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            shift = At.Shift.AFTER))
    private <E extends Entity> void kaleido$popOhhYeYePose(E entity, double x, double y, double z, float rotationYaw,
                                                           float partialTick, PoseStack pose, MultiBufferSource buffer,
                                                           int packedLight, CallbackInfo ci) {
        if (OhhYeYeClientEffect.isAffected(entity) && entity.level() != null) {
            pose.popPose();
        }
    }
}
