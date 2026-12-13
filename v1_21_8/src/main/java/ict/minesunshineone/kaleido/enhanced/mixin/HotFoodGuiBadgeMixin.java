package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.HotFoodGuiBadge;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
abstract class HotFoodGuiBadgeMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void kaleido$drawHotFoodBadge(Font font, ItemStack stack, int x, int y, String countText, CallbackInfo ci) {
        HotFoodGuiBadge.renderBadge((GuiGraphics) (Object) this, stack, x, y);
    }
}
