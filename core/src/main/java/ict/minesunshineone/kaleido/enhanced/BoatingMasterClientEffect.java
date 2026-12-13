package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedMath;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * WorldLiquor Boating Master (船长的祝福, ict_kaleidoscope:boating_master/self_v1):
 * Scales local boat horizontal velocity by (1.3 + min(1.0, amp * 0.2)), capped at 1.2 blocks/tick,
 * and brakes by 0.85x when forward input is released.
 */
public final class BoatingMasterClientEffect {
    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static UUID identity;
    private static int amplifier = -1;

    private BoatingMasterClientEffect() { }

    public static void receive(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (data == null || mc.getConnection() != listener || mc.player == null || mc.level == null) {
            return;
        }
        if (data.length == 0) {
            clear(listener);
            return;
        }
        Integer amp = EnhancedWire.readAmplifier(data);
        if (amp == null || amp < 0) {
            clear(listener);
            return;
        }
        owner = new WeakReference<>(listener);
        identity = mc.player.getUUID();
        amplifier = amp;
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || owner.get() == listener) {
            amplifier = -1;
            identity = null;
            owner.clear();
        }
    }

    public static void applyBoatTick(Entity boat, Player controller, boolean inputUp) {
        if (amplifier < 0 || controller == null || !boat.level().isClientSide()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != controller || mc.getConnection() != owner.get() || !controller.getUUID().equals(identity)) {
            return;
        }
        Vec3 vel = boat.getDeltaMovement();
        EnhancedMath.VelocityXZ next = EnhancedMath.boatingMasterVelocity(vel.x, vel.z, inputUp, amplifier);
        if (next.changed()) {
            boat.setDeltaMovement(next.x(), vel.y, next.z());
        }
    }
}
