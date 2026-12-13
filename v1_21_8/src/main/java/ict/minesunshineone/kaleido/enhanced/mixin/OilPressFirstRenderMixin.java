package ict.minesunshineone.kaleido.enhanced.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class OilPressFirstRenderMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void kaleido$renderStrike(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
                                      float swingProgress, ItemStack stack, float equippedProgress, PoseStack pose,
                                      MultiBufferSource buffer, int combinedLight, CallbackInfo ci) {
        if (!(player instanceof OilPressClient.Actor actor)) {
            return;
        }
        float progress = actor.kaleido$pressFraction(partialTicks);
        if (progress < 0.0f) {
            return;
        }
        ItemStack tool = actor.kaleido$pressTool();
        if (tool.isEmpty()) {
            return;
        }
        if (hand == InteractionHand.MAIN_HAND) {
            OilPressClient.renderFirstPerson((ItemInHandRenderer) (Object) this, player,
                    OilPressMotion.firstPerson(progress), tool, pose, buffer, combinedLight);
        }
        ci.cancel();
    }
}
