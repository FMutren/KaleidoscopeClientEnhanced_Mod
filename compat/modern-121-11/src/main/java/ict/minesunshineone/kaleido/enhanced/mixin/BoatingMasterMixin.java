package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.BoatingMasterClientEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractBoat.class)
abstract class BoatingMasterMixin {
    @Shadow private boolean inputUp;

    @Inject(method = "tick", at = @At("HEAD"))
    private void kaleido$boatingMasterSpeed(CallbackInfo ci) {
        AbstractBoat boat = (AbstractBoat) (Object) this;
        if (boat.getControllingPassenger() instanceof Player controller) {
            BoatingMasterClientEffect.applyBoatTick(boat, controller, this.inputUp);
        }
    }
}
