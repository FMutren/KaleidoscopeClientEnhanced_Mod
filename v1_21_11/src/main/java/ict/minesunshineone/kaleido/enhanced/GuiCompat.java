package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** MC 1.21.11 GuiGraphics primitives (RenderPipelines.GUI_TEXTURED + Identifier). */
public final class GuiCompat {
    private static final Identifier EFFECT_BG_SPRITE = Identifier.withDefaultNamespace("hud/effect_background");

    private GuiCompat() { }

    public static void nextStratum(GuiGraphics graphics) {
        graphics.nextStratum();
    }

    public static void blitEffectBackground(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, EFFECT_BG_SPRITE, x, y, 24, 24);
    }

    public static void blitTinted(GuiGraphics graphics, Object texture, int x, int y,
                                  float u, float v, int w, int h, int texW, int texH, int argb) {
        if (texture instanceof Identifier id) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, texW, texH, argb);
        }
    }

    public static void blitHotBadge(GuiGraphics graphics, Object texture, int x, int y) {
        if (texture instanceof Identifier id) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0f, 0.0f, 16, 16, 64, 64, 64, 64);
        }
    }
}
