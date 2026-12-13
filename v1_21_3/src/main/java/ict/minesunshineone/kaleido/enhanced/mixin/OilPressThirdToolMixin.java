package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class OilPressThirdToolMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void kaleido$independentTool(LivingEntityRenderState state, BakedModel model, ItemStack item,
                                         ItemDisplayContext displayContext, HumanoidArm arm, PoseStack pose,
                                         MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (arm != state.mainArm || !(state instanceof OilPressClient.Frame frame)
                || frame.kaleido$pressTime() < 0.0f || frame.kaleido$pressTool().isEmpty()
                || frame.kaleido$pressModel() == null) {
            return;
        }
        OilPressClient.renderThirdPersonTool(
                OilPressMotion.thirdPerson(frame.kaleido$pressTime(), arm == HumanoidArm.RIGHT),
                frame.kaleido$pressTool(), frame.kaleido$pressModel(), pose, buffer, packedLight);
        ci.cancel();
    }
}
