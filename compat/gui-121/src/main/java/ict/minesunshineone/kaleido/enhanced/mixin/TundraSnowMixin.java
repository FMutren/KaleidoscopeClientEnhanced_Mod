package ict.minesunshineone.kaleido.enhanced.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import ict.minesunshineone.kaleido.enhanced.TundraClientPrediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PowderSnowBlock.class)
abstract class TundraSnowMixin {
    @Inject(method = "canEntityWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void kaleido$effectOnThisEntity(Entity actor, CallbackInfoReturnable<Boolean> cir) {
        if (TundraClientPrediction.hasEffect(actor)) {
            cir.setReturnValue(true);
        }
    }

    @ModifyExpressionValue(method = "canEntityWalkOnPowderSnow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean kaleido$omitPlayerTypeOverlayForOtherPlayers(boolean original, Entity actor) {
        return original && !TundraClientPrediction.ignoreSyntheticSnow(actor);
    }
}
