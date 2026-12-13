package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import ict.minesunshineone.kaleido.enhanced.LavaSwimClientPrediction;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class LavaSwimFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void kaleido$warmLavaFogColor(Camera camera, float partialTick, ClientLevel level,
                                                 int renderDistance, float darkenWorldAmount, CallbackInfo ci) {
        if (camera.getEntity() instanceof Player player && LavaSwimClientPrediction.active(player)
                && camera.getFluidInCamera() == FogType.LAVA) {
            fogRed = 0.9f;
            fogGreen = 0.6f;
            fogBlue = 0.3f;
            RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0f);
        }
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void kaleido$clearLavaFog(Camera camera, FogRenderer.FogMode fogMode, float farPlaneDistance,
                                             boolean thickFog, float partialTick, CallbackInfo ci) {
        if (camera.getEntity() instanceof Player player && LavaSwimClientPrediction.active(player)
                && camera.getFluidInCamera() == FogType.LAVA) {
            RenderSystem.setShaderFogStart(0.1f);
            RenderSystem.setShaderFogEnd(Math.min(farPlaneDistance, 48.0f));
        }
    }
}
