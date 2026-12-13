package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.DreamClientPrediction;
import ict.minesunshineone.kaleido.enhanced.LavaSwimming;
import ict.minesunshineone.kaleido.enhanced.McCompat;
import ict.minesunshineone.kaleido.enhanced.OilClientPrediction;
import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerEnhancedMixin implements OilPressClient.Actor {
    @Unique private OilPressMotion.Clock kaleido$press;
    @Unique private ItemStack kaleido$pressStartTool = ItemStack.EMPTY;
    @Unique private Level kaleido$pressLevel;
    @Unique private int kaleido$pressSlot;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void kaleido$oilInput(CallbackInfo ci) {
        OilClientPrediction.beginStep((Player) (Object) this);
    }

    // --- Lava Swim ---
    @Inject(method = "isSwimming", at = @At("HEAD"), cancellable = true)
    private void kaleido$lavaSwimming(CallbackInfoReturnable<Boolean> cir) {
        Player actor = (Player) (Object) this;
        if (LavaSwimming.activeLava(actor) != null) {
            cir.setReturnValue(actor.getDeltaMovement().lengthSqr() > 0.001);
        }
    }

    // --- End Dream look lift ---
    @Inject(method = "travel", at = @At("HEAD"))
    private void kaleido$dreamLookLift(Vec3 input, CallbackInfo ci) {
        Player actor = (Player) (Object) this;
        if (!DreamClientPrediction.predicts(actor) || !actor.isSwimming() || actor.isPassenger() || McCompat.isJumpingLiving(actor)) {
            return;
        }
        double lookY = actor.getLookAngle().y;
        if (lookY <= 0 || !actor.level().getFluidState(BlockPos.containing(actor.getX(), actor.getY() + 1 - 0.1, actor.getZ())).isEmpty()) {
            return;
        }
        Vec3 motion = actor.getDeltaMovement();
        actor.setDeltaMovement(motion.add(0, DreamClientPrediction.lift(motion.y, lookY), 0));
    }

    // --- Grilling Oil Press animation actor ---
    @Override
    public void kaleido$startPress(int sequence, ItemStack tool) {
        Player player = (Player) (Object) this;
        if (this.kaleido$press == null || this.kaleido$pressLevel != player.level()) {
            this.kaleido$press = new OilPressMotion.Clock();
        }
        if (this.kaleido$press.accept(sequence, player.tickCount)) {
            this.kaleido$pressStartTool = tool;
            this.kaleido$pressLevel = player.level();
            this.kaleido$pressSlot = McCompat.selectedSlot(player);
        }
    }

    @Override
    public float kaleido$pressFraction(float partial) {
        Player player = (Player) (Object) this;
        return this.kaleido$press == null || player.level() != this.kaleido$pressLevel
                || !player.isAlive() || player.isSpectator()
                ? -1.0f
                : this.kaleido$press.fraction(player.tickCount, partial);
    }

    @Override
    public ItemStack kaleido$pressTool() {
        Player player = (Player) (Object) this;
        if (this.kaleido$pressStartTool.isEmpty() || McCompat.selectedSlot(player) != this.kaleido$pressSlot) {
            return ItemStack.EMPTY;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return this.kaleido$pressStartTool;
        }
        return held.is(this.kaleido$pressStartTool.getItem()) ? held : ItemStack.EMPTY;
    }
}
