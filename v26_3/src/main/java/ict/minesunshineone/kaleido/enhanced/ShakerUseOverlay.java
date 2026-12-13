package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.lang.ref.WeakReference;

/**
 * Tavern Shaker Active Progress Bar (ict_kaleidoscope:shaker_use/v1):
 * Renders kaleidoscope_tavern:textures/gui/shaker.png track (181x17) at (w/2-91, h/2+32)
 * and moving cursor (11x13) at (x + round((ticksUsing + partialTick) * 1.5), y - 6).
 */
public final class ShakerUseOverlay {
    private static final Identifier SHAKER_TEXTURE = Identifier.fromNamespaceAndPath("kaleidoscope_tavern", "textures/gui/shaker.png");

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static boolean active;
    private static int ticksUsing;
    private static int maxTicks;
    private static int lastSyncTick;

    private ShakerUseOverlay() { }

    public static void receive(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (data == null || mc.getConnection() != listener) {
            return;
        }
        owner = new WeakReference<>(listener);
        if (data.length == 0) {
            active = false;
            return;
        }
        EnhancedWire.ShakerUsePacket pkt = EnhancedWire.ShakerUsePacket.decode(data);
        if (pkt == null || !pkt.active()) {
            active = false;
            return;
        }
        active = true;
        ticksUsing = pkt.ticksUsing();
        maxTicks = pkt.maxTicks() > 0 ? pkt.maxTicks() : 120;
        lastSyncTick = mc.player != null ? mc.player.tickCount : 0;
    }

    public static void tick() {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() != owner.get()) {
            active = false;
            return;
        }
        if (mc.player.tickCount - lastSyncTick > 15) {
            active = false;
            return;
        }
        if (!mc.isPaused() && ticksUsing < maxTicks) {
            ticksUsing++;
        }
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || owner.get() == listener) {
            active = false;
            owner.clear();
        }
    }

    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() != owner.get() || mc.gui.screen() != null) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        int trackX = w / 2 - 91;
        int trackY = h / 2 + 32;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float progressTicks = Math.min(maxTicks, ticksUsing + partial);
        int offsetX = Mth.clamp(Math.round(progressTicks * 1.5f), 0, 170);

        graphics.blit(RenderPipelines.GUI_TEXTURED, SHAKER_TEXTURE, trackX, trackY, 0.0f, 0.0f, 181, 17, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, SHAKER_TEXTURE, trackX + offsetX, trackY - 6, 181.0f, 0.0f, 11, 13, 256, 256);
    }
}
