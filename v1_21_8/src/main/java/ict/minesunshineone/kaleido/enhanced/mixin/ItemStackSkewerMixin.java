package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.SkewerClockState;
import ict.minesunshineone.kaleido.enhanced.wire.AlternateSkewerClock;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemStackSkewerMixin {
    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true)
    private void kaleido$nativeSkewerDuration(LivingEntity actor, CallbackInfoReturnable<Integer> cir) {
        if (actor instanceof SkewerClockState clock && clock.kaleido$alternateSkewerClock((ItemStack) (Object) this)
                && cir.getReturnValueI() == AlternateSkewerClock.DEFAULT_TICKS) {
            cir.setReturnValue(AlternateSkewerClock.ALTERNATE_TICKS);
        }
    }
}
