package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.SkewerLocalAudio;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
abstract class SkewerSoundManagerMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void kaleido$singleSkewerClip(SoundInstance clip, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (SkewerLocalAudio.ignore((SoundManager) (Object) this, clip)) {
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }

    @Inject(method = "stop()V", at = @At("HEAD"))
    private void kaleido$clearSkewerClips(CallbackInfo ci) {
        SkewerLocalAudio.clear((SoundManager) (Object) this);
    }
}
