package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.LavaSwimClientPrediction;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class LavaSwimFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void kaleido$clearLavaFog(Camera camera, int chunks, DeltaTracker time, float darken, ClientLevel world,
                                      CallbackInfoReturnable<FogData> cir) {
        if (!(camera.entity() instanceof Player player) || !LavaSwimClientPrediction.active(player)
                || camera.getFluidInCamera() != FogType.LAVA) {
            return;
        }
        FogData data = cir.getReturnValue();
        data.color.set(0.9f, 0.6f, 0.3f, data.color.w);
        data.environmentalStart = 0.1f;
        data.environmentalEnd = Math.min(chunks * 16f, 48f);
        data.skyEnd = data.environmentalEnd;
        data.cloudEnd = data.environmentalEnd;
    }
}
