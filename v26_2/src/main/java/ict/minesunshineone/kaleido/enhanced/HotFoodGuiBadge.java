package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Grilling HotFoodGuiBadge:
 * Draws crisp 16x16 kaleidoscope_grilling:textures/gui/hot_food_badge.png over hot food items
 * in inventory/hotbar without inheriting enchantment glint (toggleable via config.hotFoodBadgeEnabled).
 */
public final class HotFoodGuiBadge {
    private static final Identifier BADGE_TEXTURE = Identifier.fromNamespaceAndPath("kaleidoscope_grilling", "textures/gui/hot_food_badge.png");
    private static final String MARKER_KEY = "kaleidoscope_grilling:hot_badge";
    private static final String HEAT_KEY = "kaleidoscope_grilling:hot_until";

    private HotFoodGuiBadge() { }

    public static boolean isHot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return false;
        }
        var tag = customData.copyTag();
        var pbv = tag.getCompound("PublicBukkitValues").orElse(null);
        if (pbv == null) {
            return false;
        }
        if (pbv.getByteOr(MARKER_KEY, (byte) 0) == 1) {
            return true;
        }
        long hotUntil = pbv.getLongOr(HEAT_KEY, 0L);
        if (hotUntil <= 0L) {
            return false;
        }
        if (hotUntil > 100_000_000_000L) {
            return hotUntil > System.currentTimeMillis();
        }
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && hotUntil > mc.level.getGameTime();
    }

    public static void extractBadge(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        if (!EnhancedConfig.get().hotFoodBadgeEnabled || !isHot(stack)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!HudTextures.present(mc, BADGE_TEXTURE)) {
            return;
        }
        // hot_food_badge.png is 64x64; scale the full 64x64 region into the 16x16 item slot
        graphics.blit(RenderPipelines.GUI_TEXTURED, BADGE_TEXTURE, x, y, 0.0f, 0.0f, 16, 16, 64, 64, 64, 64);
    }
}
