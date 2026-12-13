package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** MC 1.21.1 GuiGraphics primitives with try/finally RenderSystem state restoration. */
public final class GuiCompat {
    private static final ResourceLocation EFFECT_BG_SPRITE = ResourceLocation.withDefaultNamespace("hud/effect_background");

    private GuiCompat() { }

    public static void nextStratum(GuiGraphics graphics) { }

    public static void blitEffectBackground(GuiGraphics graphics, int x, int y) {
        RenderSystem.enableBlend();
        try {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.blitSprite(EFFECT_BG_SPRITE, x, y, 24, 24);
        } finally {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        }
    }

    public static void blitTinted(GuiGraphics graphics, Object texture, int x, int y,
                                  float u, float v, int w, int h, int texW, int texH, int argb) {
        if (!(texture instanceof ResourceLocation rl)) {
            return;
        }
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        try {
            graphics.setColor(r, g, b, a);
            graphics.blit(rl, x, y, u, v, w, h, texW, texH);
        } finally {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        }
    }

    public static void blitHotBadge(GuiGraphics graphics, Object texture, int x, int y) {
        if (!(texture instanceof ResourceLocation rl)) {
            return;
        }
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        try {
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.pose().translate(0.0f, 0.0f, 200.0f);
            graphics.blit(rl, x, y, 16, 16, 0.0f, 0.0f, 64, 64, 64, 64);
        } finally {
            graphics.pose().popPose();
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        }
    }
}
