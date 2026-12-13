package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class OilPressPlayerExtractMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;F)V",
            at = @At("TAIL"))
    private void kaleido$extractStrike(AbstractClientPlayer entity, PlayerRenderState state, float partial, CallbackInfo ci) {
        var frame = (OilPressClient.Frame) state;
        frame.kaleido$pressTime(-1.0f);
        frame.kaleido$pressTool(ItemStack.EMPTY);
        frame.kaleido$pressModel(null);
        if (!(entity instanceof OilPressClient.Actor actor)) {
            return;
        }
        float progress = actor.kaleido$pressFraction(partial);
        if (progress < 0.0f) {
            return;
        }
        frame.kaleido$pressTime(progress);
        var tool = actor.kaleido$pressTool();
        if (!tool.isEmpty()) {
            frame.kaleido$pressTool(tool.copy());
            frame.kaleido$pressModel(Minecraft.getInstance().getItemRenderer()
                    .resolveItemModel(tool, entity, ItemDisplayContext.FIXED));
        }
    }
}
