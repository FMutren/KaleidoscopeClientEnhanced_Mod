package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.NumbGaitRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
abstract class HumanoidRenderStateMixin implements NumbGaitRenderState {
    @Unique private boolean kaleido$numbGait;

    @Override
    public boolean kaleido$numbGait() {
        return this.kaleido$numbGait;
    }

    @Override
    public void kaleido$numbGait(boolean active) {
        this.kaleido$numbGait = active;
    }
}
