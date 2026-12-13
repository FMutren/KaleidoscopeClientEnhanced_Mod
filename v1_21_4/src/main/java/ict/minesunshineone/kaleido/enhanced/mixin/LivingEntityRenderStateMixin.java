package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.ChefRenderState;
import ict.minesunshineone.kaleido.enhanced.ReverseGravityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class LivingEntityRenderStateMixin implements ReverseGravityRenderState, ChefRenderState {
    @Unique private boolean kaleido$reverseGravity;
    @Unique private boolean kaleido$chef;

    @Override
    public boolean kaleido$reverseGravity() {
        return this.kaleido$reverseGravity;
    }

    @Override
    public void kaleido$reverseGravity(boolean active) {
        this.kaleido$reverseGravity = active;
    }

    @Override
    public boolean kaleido$chef() {
        return this.kaleido$chef;
    }

    @Override
    public void kaleido$chef(boolean chef) {
        this.kaleido$chef = chef;
    }
}
