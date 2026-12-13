package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public final class TropicalClientPrediction {
    private TropicalClientPrediction() { }

    public static Float factor(LivingEntity actor) {
        if (!actor.level().dimension().equals(Level.NETHER) || !UnifiedTrackedEffect.TROPICAL.active(actor)) {
            return null;
        }
        float friction = actor.level().getBlockState(actor.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
        return EnhancedWire.tropicalSpeed(friction, (float) actor.getAttributeValue(Attributes.MOVEMENT_EFFICIENCY));
    }
}
