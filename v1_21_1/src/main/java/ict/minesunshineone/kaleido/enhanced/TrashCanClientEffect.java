package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Cookery Trash Can seat effect (ict_kaleidoscope:trash_can_seat/v1):
 * - Full-screen trash_can_overlay.png when local player is seated in first-person
 * - Locks camera pitch to 0
 * - Hides tracked player model
 */
public final class TrashCanClientEffect {
    private static final ResourceLocation OVERLAY_PRIMARY = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "textures/gui/trash_can_overlay.png");
    private static final ResourceLocation OVERLAY_ALT = ResourceLocation.fromNamespaceAndPath("kaleidoscopecookery", "textures/gui/trash_can_overlay.png");

    private TrashCanClientEffect() { }

    public static boolean isSeatedInTrashCan(Entity entity) {
        return entity != null && UnifiedTrackedEffect.TRASH_CAN_SEAT.active(entity);
    }

    public static boolean isLocalFirstPersonSeated() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null
                && mc.options.getCameraType().isFirstPerson()
                && UnifiedTrackedEffect.TRASH_CAN_SEAT.active(mc.player);
    }

    public static void renderOverlay(GuiGraphics graphics) {
        if (!isLocalFirstPersonSeated()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation texture = HudTextures.present(mc, OVERLAY_PRIMARY)
                ? OVERLAY_PRIMARY
                : OVERLAY_ALT;
        if (texture == OVERLAY_ALT && !HudTextures.present(mc, OVERLAY_ALT)) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        RenderSystem.enableBlend();
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        graphics.blit(texture, 0, 0, 0.0f, 0.0f, w, h, w, h);
    }
}
