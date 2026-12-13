package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

import static ict.minesunshineone.kaleido.enhanced.SkewerHudState.*;

/** Grilling skewer eating HUD renderer for MC 1.21.1-1.21.11. */
public final class SkewerHudOverlay {
    private SkewerHudOverlay() { }

    public static void clear() {
        SkewerHudState.clear();
    }

    public static boolean receive(ClientPacketListener connection, Component text) {
        return SkewerHudState.receive(connection, text);
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Frame frame = SkewerHudState.prepareFrame(graphics.guiWidth(), graphics.guiHeight(), delta);
        if (frame == null) {
            return;
        }
        Object base = HudTextures.of(NS, BASE_PATH);
        GuiCompat.blitTinted(graphics, base, frame.x(), frame.y(), 0.0f, 0.0f, WIDTH, HEIGHT, WIDTH, HEIGHT, -1);
        if (frame.fill() > 0) {
            Object bar = HudTextures.of(NS, frame.ready() ? GREEN_PATH : YELLOW_PATH);
            GuiCompat.blitTinted(graphics, bar, frame.x(), frame.y(), 0.0f, 0.0f, frame.fill(), HEIGHT, WIDTH, HEIGHT, -1);
        }
        int atlasWidth = frame.atlasWidth();
        int atlasHeight = frame.atlasHeight();
        if (atlasWidth != 16 * ICON || atlasHeight <= 0 || atlasHeight % ICON != 0) {
            return;
        }
        Object atlas = HudTextures.of(NS, ATLAS_PATH);
        for (Layer layer : frame.layers()) {
            int cell = layer.index() + (frame.ready() ? 0 : 1);
            int v = (cell / 16) * ICON;
            if (v >= atlasHeight) {
                continue;
            }
            int tint = frame.ready() ? layer.argb() : EnhancedMath.skewerDim(layer.argb());
            GuiCompat.blitTinted(graphics, atlas, frame.iconX(), frame.iconY(),
                    (cell % 16) * ICON, v, ICON, ICON, atlasWidth, atlasHeight, tint);
        }
    }
}
