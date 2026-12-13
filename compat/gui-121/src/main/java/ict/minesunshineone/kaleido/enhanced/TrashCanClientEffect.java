package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;

/** Cookery Trash Can seat overlay renderer for MC 1.21.1-1.21.11. */
public final class TrashCanClientEffect {
    private TrashCanClientEffect() { }

    public static boolean isSeatedInTrashCan(Entity entity) {
        return TrashCanState.isSeatedInTrashCan(entity);
    }

    public static boolean isLocalFirstPersonSeated() {
        return TrashCanState.isLocalFirstPersonSeated();
    }

    public static void renderOverlay(GuiGraphics graphics) {
        Object texture = TrashCanState.activeTexture(Minecraft.getInstance());
        if (texture == null) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        GuiCompat.blitTinted(graphics, texture, 0, 0, 0.0f, 0.0f, w, h, w, h, -1);
    }
}
