package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.OhhYeYeRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
abstract class EntityRenderStateMixin implements OhhYeYeRenderState {
    @Unique private boolean kaleido$ohhYeYe;
    @Unique private double kaleido$ohhYeYeTime;

    @Override
    public boolean kaleido$ohhYeYe() {
        return this.kaleido$ohhYeYe;
    }

    @Override
    public void kaleido$ohhYeYe(boolean active) {
        this.kaleido$ohhYeYe = active;
    }

    @Override
    public double kaleido$ohhYeYeTime() {
        return this.kaleido$ohhYeYeTime;
    }

    @Override
    public void kaleido$ohhYeYeTime(double time) {
        this.kaleido$ohhYeYeTime = time;
    }
}
