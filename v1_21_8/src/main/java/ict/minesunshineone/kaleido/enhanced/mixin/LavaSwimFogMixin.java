package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.LavaSwimClientPrediction;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LavaFogEnvironment.class)
abstract class LavaSwimFogMixin {
    @Unique private static final int KALEIDO_LAVA_SWIM_COLOR = ARGB.color(255, Math.round(0.9f * 255.0f), Math.round(0.6f * 255.0f), Math.round(0.3f * 255.0f));

    @Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
    private void kaleido$clearLavaFogColor(ClientLevel level, Camera camera, int renderDistance, float darkenWorldAmount,
                                           CallbackInfoReturnable<Integer> cir) {
        if (camera.getEntity() instanceof Player player && LavaSwimClientPrediction.active(player)) {
            cir.setReturnValue(KALEIDO_LAVA_SWIM_COLOR);
        }
    }

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void kaleido$clearLavaFogDistance(FogData data, Entity entity, BlockPos pos, ClientLevel level,
                                              float renderDistance, DeltaTracker delta, CallbackInfo ci) {
        if (!(entity instanceof Player player) || !LavaSwimClientPrediction.active(player)) {
            return;
        }
        data.environmentalStart = 0.1f;
        data.environmentalEnd = Math.min(renderDistance, 48.0f);
        data.skyEnd = data.environmentalEnd;
        data.cloudEnd = data.environmentalEnd;
    }
}
