package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** MC 1.21.3-1.21.5 GuiGraphics primitives (RenderType::guiTextured). */
public final class GuiCompat {
    private static final ResourceLocation EFFECT_BG_SPRITE = ResourceLocation.withDefaultNamespace("hud/effect_background");

    private GuiCompat() { }

    public static void nextStratum(GuiGraphics graphics) { }

    public static void blitEffectBackground(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(RenderType::guiTextured, EFFECT_BG_SPRITE, x, y, 24, 24);
    }

    public static void blitTinted(GuiGraphics graphics, Object texture, int x, int y,
                                  float u, float v, int w, int h, int texW, int texH, int argb) {
        if (texture instanceof ResourceLocation rl) {
            graphics.blit(RenderType::guiTextured, rl, x, y, u, v, w, h, texW, texH, argb);
        }
    }

    public static void blitHotBadge(GuiGraphics graphics, Object texture, int x, int y) {
        if (!(texture instanceof ResourceLocation rl)) {
            return;
        }
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0f, 0.0f, 200.0f);
            graphics.blit(RenderType::guiTextured, rl, x, y, 0.0f, 0.0f, 16, 16, 64, 64, 64, 64);
        } finally {
            graphics.pose().popPose();
        }
    }
}
