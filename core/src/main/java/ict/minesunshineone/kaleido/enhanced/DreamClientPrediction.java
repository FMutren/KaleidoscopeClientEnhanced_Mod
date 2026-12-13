package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;

public final class DreamClientPrediction {
    private DreamClientPrediction() { }

    public static boolean active(Entity entity) {
        return entity instanceof Player && UnifiedTrackedEffect.DREAM.active(entity);
    }

    public static boolean predicts(Entity entity) {
        return entity == Minecraft.getInstance().player && entity instanceof Player player
                && !player.getAbilities().flying && !player.isSpectator() && active(entity);
    }

    public static boolean fluid(Player player, FluidState fluid) {
        return predicts(player) && fluid.isEmpty() && player.isAffectedByFluids() && !player.canStandOnFluid(fluid);
    }

    public static double lift(double velocityY, double lookY) {
        return EnhancedMath.dreamLookLift(velocityY, lookY);
    }
}
