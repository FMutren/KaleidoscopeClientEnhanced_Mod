package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.util.Mth;

import java.lang.ref.WeakReference;

/** Shared state for Tavern Shaker Active Progress Bar (ict_kaleidoscope:shaker_use/v1). */
public final class ShakerUseState {
    public static final String NS = "kaleidoscope_tavern";
    public static final String PATH = "textures/gui/shaker.png";

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static boolean active;
    private static int ticksUsing;
    private static int maxTicks;
    private static int lastSyncTick;

    private ShakerUseState() { }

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

    public static int cursorOffset(Minecraft mc, float partialTick) {
        if (!active || mc.player == null || mc.getConnection() != owner.get() || McCompat.hasOpenScreen(mc)) {
            return -1;
        }
        float progressTicks = Math.min(maxTicks, ticksUsing + partialTick);
        return Mth.clamp(Math.round(progressTicks * 1.5f), 0, 170);
    }
}
