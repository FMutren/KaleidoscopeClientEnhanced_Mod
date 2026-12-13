package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class OilPressThirdToolMixin {
    @Shadow @Final private ItemInHandRenderer itemInHandRenderer;

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void kaleido$independentTool(LivingEntity entity, ItemStack itemStack, ItemDisplayContext displayContext,
                                         HumanoidArm arm, PoseStack pose, MultiBufferSource buffer, int packedLight,
                                         CallbackInfo ci) {
        if (arm != entity.getMainArm() || !(entity instanceof OilPressClient.Actor actor)) {
            return;
        }
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float progress = actor.kaleido$pressFraction(partial);
        if (progress < 0.0f) {
            return;
        }
        ItemStack tool = actor.kaleido$pressTool();
        if (tool.isEmpty()) {
            return;
        }
        OilPressClient.renderTool(this.itemInHandRenderer, entity,
                OilPressMotion.thirdPerson(progress, arm == HumanoidArm.RIGHT), tool, pose, buffer, packedLight);
        ci.cancel();
    }
}
