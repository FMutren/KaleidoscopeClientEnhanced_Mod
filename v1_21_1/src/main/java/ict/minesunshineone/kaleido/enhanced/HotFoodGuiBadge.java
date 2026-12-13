package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Grilling HotFoodGuiBadge for MC 1.21.1:
 * Draws crisp 16x16 kaleidoscope_grilling:textures/gui/hot_food_badge.png over hot food items
 * in inventory/hotbar without inheriting enchantment glint.
 */
public final class HotFoodGuiBadge {
    private static final ResourceLocation BADGE_TEXTURE = ResourceLocation.fromNamespaceAndPath("kaleidoscope_grilling", "textures/gui/hot_food_badge.png");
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
        CompoundTag tag = customData.copyTag();
        if (!tag.contains("PublicBukkitValues", 10)) {
            return false;
        }
        CompoundTag pbv = tag.getCompound("PublicBukkitValues");
        if (pbv.getByte(MARKER_KEY) == 1) {
            return true;
        }
        long hotUntil = pbv.getLong(HEAT_KEY);
        if (hotUntil <= 0L) {
            return false;
        }
        if (hotUntil > 100_000_000_000L) {
            return hotUntil > System.currentTimeMillis();
        }
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && hotUntil > mc.level.getGameTime();
    }

    public static void renderBadge(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (!EnhancedConfig.get().hotFoodBadgeEnabled || !isHot(stack)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!HudTextures.present(mc, BADGE_TEXTURE)) {
            return;
        }
        RenderSystem.enableBlend();
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, 0.0f, 200.0f);
        graphics.blit(BADGE_TEXTURE, x, y, 16, 16, 0.0f, 0.0f, 64, 64, 64, 64);
        graphics.pose().popPose();
    }
}
