package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * WorldLiquor Treasure Sense (ict_kaleidoscope:treasure_sense/v1) for MC 1.21.9-1.21.10:
 * 1) Renders depth-bypassed (DepthTestFunction.NO_DEPTH_TEST) gold (#FFD700) 3D LINES wireframes via Blaze3D RenderPipeline.
 * 2) Applies yellow client-side glowing highlight on synced loot minecart entity IDs.
 */
public final class TreasureSenseClientEffect {
    public static final int GOLD_ARGB = 0xFFFFD700;
    public static final int GOLD_RGB = 0xFFD700;

    private static final RenderPipeline XRAY_LINES_PIPELINE = RenderPipeline.builder()
            .withLocation(ResourceLocation.fromNamespaceAndPath("kaleidoscope_client_enhanced", "pipeline/treasure_sense_lines"))
            .withVertexShader("core/rendertype_lines")
            .withFragmentShader("core/rendertype_lines")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withUniform("Globals", UniformType.UNIFORM_BUFFER)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withCull(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES)
            .build();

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

    public static void renderWireframes(PoseStack poseStack, double camX, double camY, double camZ) {
        if (!hasBlocks()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(-camX, -camY, -camZ);

        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        PoseStack.Pose pose = poseStack.last();
        for (BlockPos pos : highlightedBlocks) {
            ShapeRenderer.renderLineBox(
                    pose,
                    builder,
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    pos.getX() + 1.0,
                    pos.getY() + 1.0,
                    pos.getZ() + 1.0,
                    1.0F,
                    0.843F,
                    0.0F,
                    1.0F
            );
        }
        poseStack.popPose();

        MeshData mesh = builder.build();
        if (mesh == null) {
            return;
        }
        try (mesh) {
            GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
                    RenderSystem.getModelViewMatrix(),
                    new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                    new Vector3f(),
                    RenderSystem.getTextureMatrix(),
                    2.0F
            );
            GpuBuffer vertexBuffer = XRAY_LINES_PIPELINE.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            GpuBuffer indexBuffer;
            VertexFormat.IndexType indexType;
            if (mesh.indexBuffer() == null) {
                RenderSystem.AutoStorageIndexBuffer autoIndices = RenderSystem.getSequentialBuffer(mesh.drawState().mode());
                indexBuffer = autoIndices.getBuffer(mesh.drawState().indexCount());
                indexType = autoIndices.type();
            } else {
                indexBuffer = XRAY_LINES_PIPELINE.getVertexFormat().uploadImmediateIndexBuffer(mesh.indexBuffer());
                indexType = mesh.drawState().indexType();
            }

            RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
            GpuTextureView colorView = RenderSystem.outputColorTextureOverride != null
                    ? RenderSystem.outputColorTextureOverride
                    : target.getColorTextureView();
            GpuTextureView depthView = target.useDepth
                    ? (RenderSystem.outputDepthTextureOverride != null
                    ? RenderSystem.outputDepthTextureOverride
                    : target.getDepthTextureView())
                    : null;

            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "kaleido_treasure_sense_lines",
                    colorView,
                    OptionalInt.empty(),
                    depthView,
                    OptionalDouble.empty())) {
                pass.setPipeline(XRAY_LINES_PIPELINE);
                ScissorState scissor = RenderSystem.getScissorStateForRenderTypeDraws();
                if (scissor.enabled()) {
                    pass.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height());
                }
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", dynamicTransforms);
                pass.setVertexBuffer(0, vertexBuffer);
                pass.setIndexBuffer(indexBuffer, indexType);
                pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
            }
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
