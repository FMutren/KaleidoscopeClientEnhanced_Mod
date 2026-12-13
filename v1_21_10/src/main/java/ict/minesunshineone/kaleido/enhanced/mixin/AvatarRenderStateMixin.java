package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.GrassStealthRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements GrassStealthRenderState {
    @Unique private boolean kaleido$grassHidden;

    @Override
    public boolean kaleido$grassHidden() {
        return this.kaleido$grassHidden;
    }

    @Override
    public void kaleido$grassHidden(boolean hidden) {
        this.kaleido$grassHidden = hidden;
    }
}
