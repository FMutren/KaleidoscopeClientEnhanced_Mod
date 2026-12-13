package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** Cookery Trash Can seat overlay renderer for MC 26.1-26.3. */
public final class TrashCanClientEffect {
    private TrashCanClientEffect() { }

    public static boolean isSeatedInTrashCan(Entity entity) {
        return TrashCanState.isSeatedInTrashCan(entity);
    }

    public static boolean isLocalFirstPersonSeated() {
        return TrashCanState.isLocalFirstPersonSeated();
    }

    public static void extractOverlay(GuiGraphicsExtractor graphics) {
        if (!(TrashCanState.activeTexture(Minecraft.getInstance()) instanceof Identifier texture)) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0.0f, 0.0f, w, h, w, h, -1);
    }
}
