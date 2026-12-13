package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.TreasureSenseClientEffect;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class TreasureSenseLevelMixin {
    @Inject(method = "renderDebug", at = @At("TAIL"))
    private void kaleido$renderTreasureSenseWireframes(PoseStack poseStack, MultiBufferSource bufferSource,
                                                       Camera camera, CallbackInfo ci) {
        TreasureSenseClientEffect.renderWireframes(poseStack, camera);
    }
}
