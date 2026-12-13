package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Grilling HotFoodGuiBadge renderer for MC 1.21.1-1.21.11 (zero-copy cached NBT check). */
public final class HotFoodGuiBadge {
    private HotFoodGuiBadge() { }

    public static void renderBadge(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (!EnhancedConfig.get().hotFoodBadgeEnabled) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!HudTextures.present(mc, HotFoodGuiBadgeCache.BADGE_NAMESPACE, HotFoodGuiBadgeCache.BADGE_PATH)) {
            return;
        }
        if (!HotFoodGuiBadgeCache.isHot(mc, stack)) {
            return;
        }
        Object tex = HudTextures.of(HotFoodGuiBadgeCache.BADGE_NAMESPACE, HotFoodGuiBadgeCache.BADGE_PATH);
        GuiCompat.blitHotBadge(graphics, tex, x, y);
    }
}
