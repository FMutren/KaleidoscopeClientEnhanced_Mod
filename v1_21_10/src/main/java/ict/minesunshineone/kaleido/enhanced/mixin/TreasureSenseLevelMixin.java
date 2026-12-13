package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.TreasureSenseClientEffect;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugRenderer.class)
abstract class TreasureSenseLevelMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void kaleido$renderTreasureSenseWireframes(PoseStack poseStack, Frustum frustum,
                                                       MultiBufferSource.BufferSource bufferSource,
                                                       double camX, double camY, double camZ,
                                                       boolean translucent, CallbackInfo ci) {
        if (translucent) {
            TreasureSenseClientEffect.renderWireframes(poseStack, camX, camY, camZ);
        }
    }
}
