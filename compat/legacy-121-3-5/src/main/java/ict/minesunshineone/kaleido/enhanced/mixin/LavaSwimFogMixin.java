package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.shaders.FogShape;
import ict.minesunshineone.kaleido.enhanced.LavaSwimClientPrediction;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class LavaSwimFogMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true)
    private static void kaleido$warmLavaFogColor(Camera camera, float partialTick, ClientLevel level,
                                                 int renderDistance, float darkenWorldAmount,
                                                 CallbackInfoReturnable<Vector4f> cir) {
        if (camera.getEntity() instanceof Player player && LavaSwimClientPrediction.active(player)
                && camera.getFluidInCamera() == FogType.LAVA) {
            cir.setReturnValue(new Vector4f(0.9f, 0.6f, 0.3f, 1.0f));
        }
    }

    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private static void kaleido$clearLavaFog(Camera camera, FogRenderer.FogMode fogMode, Vector4f fogColor,
                                             float farPlaneDistance, boolean thickFog, float partialTick,
                                             CallbackInfoReturnable<FogParameters> cir) {
        if (camera.getEntity() instanceof Player player && LavaSwimClientPrediction.active(player)
                && camera.getFluidInCamera() == FogType.LAVA) {
            FogParameters original = cir.getReturnValue();
            float alpha = original != null ? original.alpha() : 1.0f;
            cir.setReturnValue(new FogParameters(0.1f, Math.min(farPlaneDistance, 48.0f), FogShape.SPHERE, 0.9f, 0.6f, 0.3f, alpha));
        }
    }
}
