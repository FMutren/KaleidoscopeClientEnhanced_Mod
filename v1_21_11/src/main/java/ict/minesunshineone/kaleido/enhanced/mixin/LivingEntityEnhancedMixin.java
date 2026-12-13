package ict.minesunshineone.kaleido.enhanced.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import ict.minesunshineone.kaleido.enhanced.DreamClientPrediction;
import ict.minesunshineone.kaleido.enhanced.InvertedGravity;
import ict.minesunshineone.kaleido.enhanced.OilClientPrediction;
import ict.minesunshineone.kaleido.enhanced.SkewerClockMarker;
import ict.minesunshineone.kaleido.enhanced.SkewerClockState;
import ict.minesunshineone.kaleido.enhanced.TropicalClientPrediction;
import ict.minesunshineone.kaleido.enhanced.wire.AlternateSkewerClock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityEnhancedMixin implements SkewerClockState {
    @Shadow protected ItemStack useItem;
    @Shadow protected int useItemRemaining;
    @Shadow protected abstract double getEffectiveGravity();
    @Shadow protected abstract void travelInWater(Vec3 input, double gravity, boolean sinking, double y);

    @Unique private AlternateSkewerClock kaleido$clock;
    @Unique private CustomData kaleido$checkedData;
    @Unique private String kaleido$marker;

    @ModifyExpressionValue(method = "aiStep", allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isAffectedByFluids()Z"))
    private boolean kaleido$oilJump(boolean original) {
        return original && !((Object) this instanceof Player actor && OilClientPrediction.jump(actor));
    }

    // --- Nether Tropical Strider ---
    @Inject(method = "getBlockSpeedFactor", at = @At("HEAD"), cancellable = true)
    private void kaleido$tropicalFactor(CallbackInfoReturnable<Float> cir) {
        Float value = TropicalClientPrediction.factor((LivingEntity) (Object) this);
        if (value != null) {
            cir.setReturnValue(value);
        }
    }

    // Both paths use vanilla fluid travel without globally changing fluid detection.
    @Inject(method = "shouldTravelInFluid", at = @At("HEAD"), cancellable = true)
    private void kaleido$fluidEntry(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player actor
                && (OilClientPrediction.travel(actor) || DreamClientPrediction.fluid(actor, fluid))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "travelInFluid", at = @At("HEAD"), cancellable = true)
    private void kaleido$fluidTravel(Vec3 input, CallbackInfo ci) {
        if ((Object) this instanceof Player actor && (OilClientPrediction.travel(actor)
                || (DreamClientPrediction.predicts(actor)
                && DreamClientPrediction.fluid(actor, actor.level().getFluidState(actor.blockPosition()))))) {
            this.travelInWater(input, this.getEffectiveGravity(), actor.getDeltaMovement().y <= 0, actor.getY());
            ci.cancel();
        }
    }

    // --- Reverse Gravity ---
    @Inject(method = "tick", at = @At("HEAD"))
    private void kaleido$reverseAir(CallbackInfo ci) {
        if ((Object) this instanceof Player player && InvertedGravity.active(player)
                && !player.getAbilities().flying && !player.isInWater() && !player.isInLava()
                && !player.hasEffect(MobEffects.LEVITATION)) {
            double boost = player.hasEffect(MobEffects.SLOW_FALLING) ? 0.09 : 0.16;
            player.setDeltaMovement(player.getDeltaMovement().add(0.0, boost, 0.0));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void kaleido$ceilingGround(CallbackInfo ci) {
        if ((Object) this instanceof Player player && InvertedGravity.active(player)) {
            player.setOnGround(!player.level().noCollision(player.getBoundingBox().move(0.0, 0.1, 0.0)));
        }
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void kaleido$reverseLevitation(Vec3 input, CallbackInfo ci) {
        if ((Object) this instanceof Player player && InvertedGravity.active(player)
                && !player.getAbilities().flying && !player.isInWater() && !player.isInLava()) {
            MobEffectInstance levitation = player.getEffect(MobEffects.LEVITATION);
            if (levitation != null) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, -0.05 * (levitation.getAmplifier() + 1), motion.z);
            }
        }
    }

    @ModifyArg(method = "jumpFromGround", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V"))
    private double kaleido$reverseJump(double velocityY) {
        return InvertedGravity.active((LivingEntity) (Object) this) ? -velocityY : velocityY;
    }

    @Inject(method = "calculateFallDamage", at = @At("HEAD"), cancellable = true)
    private void kaleido$ignoreReverseFall(double distance, float multiplier, CallbackInfoReturnable<Integer> cir) {
        if (InvertedGravity.active((LivingEntity) (Object) this)) {
            cir.setReturnValue(0);
        }
    }

    // --- Grilling Alternate Skewer Clock ---
    @Inject(method = "updatingUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;updateUsingItem(Lnet/minecraft/world/item/ItemStack;)V"))
    private void kaleido$matchSkewerDuration(CallbackInfo ci) {
        var local = Minecraft.getInstance().player;
        if (local != (Object) this) {
            return;
        }
        var data = this.useItem.get(DataComponents.CUSTOM_DATA);
        if (data != this.kaleido$checkedData) {
            this.kaleido$checkedData = data;
            this.kaleido$marker = SkewerClockMarker.alternate(data);
        }
        if (this.kaleido$clock == null) {
            if (this.kaleido$marker == null) {
                return;
            }
            this.kaleido$clock = new AlternateSkewerClock();
        }
        if (this.kaleido$marker == null && !this.kaleido$clock.adjusted()) {
            return;
        }
        int vanilla = this.useItem.getItem().getUseDuration(this.useItem, local);
        this.useItemRemaining = this.kaleido$clock.reconcile(this.kaleido$marker, vanilla, this.useItemRemaining);
    }

    @Inject(method = "stopUsingItem", at = @At("RETURN"))
    private void kaleido$endSkewerClock(CallbackInfo ci) {
        if (this.kaleido$clock != null) {
            this.kaleido$clock.stopped();
        }
    }

    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("RETURN"))
    private void kaleido$serverEndedSkewer(EntityDataAccessor<?> accessor, CallbackInfo ci) {
        if (this.kaleido$clock != null && this.useItem.isEmpty()) {
            this.kaleido$clock.stopped();
        }
    }

    @Override
    public boolean kaleido$alternateSkewerClock(ItemStack stack) {
        return this.kaleido$clock != null && this.kaleido$clock.adjusted() && this.useItem == stack;
    }
}
