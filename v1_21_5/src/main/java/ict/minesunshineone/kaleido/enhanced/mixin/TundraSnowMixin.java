package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.TundraClientPrediction;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PowderSnowBlock.class)
abstract class TundraSnowMixin {
    @Inject(method = "canEntityWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void kaleido$effectOnThisEntity(Entity actor, CallbackInfoReturnable<Boolean> cir) {
        if (TundraClientPrediction.hasEffect(actor)) {
            cir.setReturnValue(true);
        }
    }

    @Redirect(method = "canEntityWalkOnPowderSnow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean kaleido$omitPlayerTypeOverlayForOtherPlayers(EntityType<?> type, TagKey<EntityType<?>> tag, Entity actor) {
        return !TundraClientPrediction.ignoreSyntheticSnow(actor) && type.is(tag);
    }
}
