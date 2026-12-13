package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;

/** Handles both Grilling's first-person orbiting crosshair AND third-person flailing gait for numb. */
public final class NumbClientPrediction {
    private static final EnhancedWire.SelfEffect SELF_CROSSHAIR = new EnhancedWire.SelfEffect();

    private NumbClientPrediction() { }

    public static void receiveSelf(ClientPacketListener listener, byte[] payload) {
        Minecraft mc = Minecraft.getInstance();
        var actor = mc.player;
        if (actor != null && actor.level() == mc.level) {
            SELF_CROSSHAIR.accept(listener, mc.getConnection(), actor, actor.getId(), actor.getUUID(), payload);
        }
    }

    public static void clear() {
        SELF_CROSSHAIR.clear();
    }

    public static boolean crosshairActive(Minecraft mc) {
        var actor = mc.player;
        if (actor == null || actor.level() != mc.level) {
            return false;
        }
        return SELF_CROSSHAIR.enabled(mc.getConnection(), actor) || UnifiedTrackedEffect.NUMB_TRACKED.active(actor);
    }

    public static boolean flailingActive(Entity actor) {
        if (actor == null) {
            return false;
        }
        if (UnifiedTrackedEffect.NUMB_TRACKED.active(actor)) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        return actor == mc.player && actor.level() == mc.level && SELF_CROSSHAIR.enabled(mc.getConnection(), actor);
    }
}
