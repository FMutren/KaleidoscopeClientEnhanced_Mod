package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * WorldLiquor Treasure Sense (宝藏感知, ict_kaleidoscope:treasure_sense/v1) for MC 1.21.1:
 * 1) Renders depth-bypassed (GL_ALWAYS) gold (#FFD700) 3D DEBUG_LINES wireframes in LevelRenderer.
 * 2) Applies yellow client-side glowing highlight on synced loot minecart entity IDs.
 */
public final class TreasureSenseClientEffect {
    public static final int GOLD_ARGB = 0xFFFFD700;
    public static final int GOLD_RGB = 0xFFD700;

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

    public static void renderWireframes(PoseStack poseStack, Camera camera) {
        if (!hasBlocks()) {
            return;
        }
        Vec3 cam = camera.getPosition();
        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f matrix = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthMask(false);
        RenderSystem.lineWidth(2.0f);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        for (BlockPos pos : highlightedBlocks) {
            addBoxEdges(builder, matrix, pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0f, pos.getY() + 1.0f, pos.getZ() + 1.0f);
        }
        MeshData mesh = builder.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }

        RenderSystem.lineWidth(1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void addBoxEdges(BufferBuilder builder, Matrix4f m,
                                    float x0, float y0, float z0, float x1, float y1, float z1) {
        // Bottom 4 edges
        edge(builder, m, x0, y0, z0, x1, y0, z0);
        edge(builder, m, x1, y0, z0, x1, y0, z1);
        edge(builder, m, x1, y0, z1, x0, y0, z1);
        edge(builder, m, x0, y0, z1, x0, y0, z0);
        // Top 4 edges
        edge(builder, m, x0, y1, z0, x1, y1, z0);
        edge(builder, m, x1, y1, z0, x1, y1, z1);
        edge(builder, m, x1, y1, z1, x0, y1, z1);
        edge(builder, m, x0, y1, z1, x0, y1, z0);
        // Vertical 4 edges
        edge(builder, m, x0, y0, z0, x0, y1, z0);
        edge(builder, m, x1, y0, z0, x1, y1, z0);
        edge(builder, m, x1, y0, z1, x1, y1, z1);
        edge(builder, m, x0, y0, z1, x0, y1, z1);
    }

    private static void edge(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1) {
        b.addVertex(m, x0, y0, z0).setColor(255, 215, 0, 255);
        b.addVertex(m, x1, y1, z1).setColor(255, 215, 0, 255);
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
