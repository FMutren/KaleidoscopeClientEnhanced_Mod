package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer;

/** Treasure Sense X-ray renderer for MC 1.21.11-26.3 (native Gizmos). */
public final class TreasureSenseClientEffect {
    public static final int GOLD_ARGB = TreasureSenseState.GOLD_ARGB;
    public static final int GOLD_RGB = TreasureSenseState.GOLD_RGB;
    private static final GizmoStyle GOLD_WIREFRAME = GizmoStyle.stroke(GOLD_ARGB, 2.0f);

    private TreasureSenseClientEffect() { }

    public static void receive(ClientPacketListener listener, byte[] data) {
        TreasureSenseState.receive(listener, data);
    }

    public static void clear(ClientPacketListener listener) {
        TreasureSenseState.clear(listener);
    }

    public static boolean hasBlocks() {
        return TreasureSenseState.hasBlocks();
    }

    public static void emitGizmos() {
        if (!TreasureSenseState.hasBlocks()) {
            return;
        }
        for (BlockPos pos : TreasureSenseState.blocks()) {
            Gizmos.cuboid(pos, GOLD_WIREFRAME).setAlwaysOnTop();
        }
    }

    public static boolean isTreasureMinecart(Entity entity) {
        return entity instanceof AbstractMinecartContainer && TreasureSenseState.isTreasureMinecart(entity);
    }
}
