package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({AvatarRenderState.class, FirstPersonHandsAndItemsRenderState.class})
abstract class OilPressFrameMixin implements OilPressClient.Frame {
    @Unique private float kaleido$pressFrameTime = -1;
    @Unique private final ItemStackRenderState kaleido$pressFrameModel = new ItemStackRenderState();

    @Override
    public float kaleido$pressTime() {
        return this.kaleido$pressFrameTime;
    }

    @Override
    public void kaleido$pressTime(float time) {
        this.kaleido$pressFrameTime = time;
    }

    @Override
    public ItemStackRenderState kaleido$pressModel() {
        return this.kaleido$pressFrameModel;
    }
}
