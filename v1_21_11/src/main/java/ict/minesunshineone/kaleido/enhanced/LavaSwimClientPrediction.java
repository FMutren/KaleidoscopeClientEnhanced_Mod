package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FluidState;

public final class LavaSwimClientPrediction {
    private LavaSwimClientPrediction() { }

    public static boolean active(Entity entity) {
        return UnifiedTrackedEffect.LAVA_SWIM.active(entity);
    }

    public static FluidState activeLava(Entity entity) {
        if (!active(entity)) {
            return null;
        }
        FluidState state = entity.level().getFluidState(entity.blockPosition());
        return state.is(FluidTags.LAVA) ? state : null;
    }

    /** True while entity has lava_swim AND is physically standing/swimming in lava (suppresses fire overlay & flames). */
    public static boolean suppressFire(Entity entity) {
        if (!active(entity)) {
            return false;
        }
        FluidState atFeet = entity.level().getFluidState(entity.blockPosition());
        if (atFeet.is(FluidTags.LAVA)) {
            return true;
        }
        FluidState atEye = entity.level().getFluidState(BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ()));
        return atEye.is(FluidTags.LAVA);
    }
}
