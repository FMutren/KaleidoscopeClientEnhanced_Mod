package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Shared state for WorldLiquor Treasure Sense (ict_kaleidoscope:treasure_sense/v1) across all 10 MC versions. */
public final class TreasureSenseState {
    public static final int GOLD_ARGB = 0xFFFFD700;
    public static final int GOLD_RGB = 0xFFD700;

    private static WeakReference<ClientPacketListener> owner = new WeakReference<>(null);
    private static List<BlockPos> highlightedBlocks = List.of();
    private static final IntOpenHashSet HIGHLIGHTED_ENTITIES = new IntOpenHashSet();

    private TreasureSenseState() { }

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
        if (highlightedBlocks.isEmpty() || !EnhancedConfig.get().treasureSenseXrayEnabled) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() != null && mc.getConnection() == owner.get();
    }

    public static List<BlockPos> blocks() {
        return highlightedBlocks;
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
