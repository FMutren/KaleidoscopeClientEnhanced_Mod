package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Tavern Shaker Active Progress Bar renderer for MC 26.1-26.3. */
public final class ShakerUseOverlay {
    private static final Identifier SHAKER_TEXTURE = Identifier.fromNamespaceAndPath(ShakerUseState.NS, ShakerUseState.PATH);

    private ShakerUseOverlay() { }

    public static void receive(ClientPacketListener listener, byte[] data) {
        ShakerUseState.receive(listener, data);
    }

    public static void tick() {
        ShakerUseState.tick();
    }

    public static void clear(ClientPacketListener listener) {
        ShakerUseState.clear(listener);
    }

    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        int offsetX = ShakerUseState.cursorOffset(Minecraft.getInstance(), delta.getGameTimeDeltaPartialTick(false));
        if (offsetX < 0) {
            return;
        }
        int trackX = graphics.guiWidth() / 2 - 91;
        int trackY = graphics.guiHeight() / 2 + 32;
        graphics.blit(RenderPipelines.GUI_TEXTURED, SHAKER_TEXTURE, trackX, trackY, 0.0f, 0.0f, 181, 17, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, SHAKER_TEXTURE, trackX + offsetX, trackY - 6, 181.0f, 0.0f, 11, 13, 256, 256);
    }
}
