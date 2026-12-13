package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.LavaSwimClientPrediction;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LavaFogEnvironment.class)
abstract class LavaSwimFogMixin {
    private static final int WARM_CLEAR_LAVA_COLOR = ARGB.colorFromFloat(1.0f, 0.9f, 0.6f, 0.3f);

    @Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
    private void kaleido$warmLavaFogColor(ClientLevel level, Camera camera, int renderDistance, float partialTick,
                                          CallbackInfoReturnable<Integer> cir) {
        if (camera.entity() instanceof Player player && LavaSwimClientPrediction.active(player)) {
            cir.setReturnValue(WARM_CLEAR_LAVA_COLOR);
        }
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private void kaleido$clearLavaFog(FogData data, Camera camera, ClientLevel world, float renderDistance,
                                      DeltaTracker time, CallbackInfo ci) {
        if (!(camera.entity() instanceof Player player) || !LavaSwimClientPrediction.active(player)) {
            return;
        }
        data.environmentalStart = 0.1f;
        data.environmentalEnd = Math.min(renderDistance, 48.0f);
        data.skyEnd = data.environmentalEnd;
        data.cloudEnd = data.environmentalEnd;
    }
}
