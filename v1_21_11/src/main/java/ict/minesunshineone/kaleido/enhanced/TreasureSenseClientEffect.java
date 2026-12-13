package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * WorldLiquor Treasure Sense (宝藏感知, ict_kaleidoscope:treasure_sense/v1):
 * 1) Renders depth-bypassed X-ray gold (#FFD700) 3D wireframe boxes via MC 1.21.11 native Gizmos.cuboid().setAlwaysOnTop().
 * 2) Applies yellow client-side glowing highlight on synced loot minecart entity IDs.
 */
public final class TreasureSenseClientEffect {
    public static final int GOLD_ARGB = 0xFFFFD700;
    public static final int GOLD_RGB = 0xFFD700;
    private static final GizmoStyle GOLD_WIREFRAME = GizmoStyle.stroke(GOLD_ARGB, 2.0f);

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static List<BlockPos> highlightedBlocks = List.of();
    private static final IntOpenHashSet HIGHLIGHTED_ENTITIES = new IntOpenHashSet();

    private TreasureSenseClientEffect() { }

    public static void receive(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (data == null || mc.getConnection() != listener) {
            return;
        }
        owner = new WeakReference<>(listener);
        if (data.length == 0) {
            highlightedBlocks = List.of();
            HIGHLIGHTED_ENTITIES.clear();
            return;
        }
        EnhancedWire.TreasureSensePacket pkt = EnhancedWire.TreasureSensePacket.decode(data);
        if (pkt == null) {
            return;
        }
        List<BlockPos> blocks = new ArrayList<>(pkt.blocks().size());
        for (EnhancedWire.BlockCoord c : pkt.blocks()) {
            blocks.add(new BlockPos(c.x(), c.y(), c.z()));
        }
        highlightedBlocks = List.copyOf(blocks);
        HIGHLIGHTED_ENTITIES.clear();
        for (int id : pkt.entityIds()) {
            HIGHLIGHTED_ENTITIES.add(id);
        }
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || owner.get() == listener) {
            highlightedBlocks = List.of();
            HIGHLIGHTED_ENTITIES.clear();
            owner.clear();
        }
    }

    public static boolean hasBlocks() {
        Minecraft mc = Minecraft.getInstance();
        return EnhancedConfig.get().treasureSenseXrayEnabled
                && !highlightedBlocks.isEmpty()
                && mc.getConnection() != null
                && mc.getConnection() == owner.get();
    }

    public static void emitGizmos() {
        if (!hasBlocks()) {
            return;
        }
        for (BlockPos pos : highlightedBlocks) {
            Gizmos.cuboid(pos, GOLD_WIREFRAME).setAlwaysOnTop();
        }
    }

    public static boolean isTreasureMinecart(Entity entity) {
        if (entity == null || HIGHLIGHTED_ENTITIES.isEmpty()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() != null && mc.getConnection() == owner.get()
                && HIGHLIGHTED_ENTITIES.contains(entity.getId());
    }
}
