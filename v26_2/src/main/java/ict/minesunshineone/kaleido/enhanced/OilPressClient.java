package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class OilPressClient {
    private OilPressClient() { }

    public interface Actor {
        void kaleido$startPress(int sequence, ItemStack tool);
        float kaleido$pressFraction(float partial);
        ItemStack kaleido$pressTool();
    }

    public interface Frame {
        float kaleido$pressTime();
        ItemStackRenderState kaleido$pressModel();
        void kaleido$pressTime(float time);
    }

    public static void receive(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        OilPressMotion.Strike strike = OilPressMotion.Strike.read(data);
        if (strike == null || mc.getConnection() != listener || mc.level == null) {
            return;
        }
        var entity = mc.level.getEntity(strike.entityId());
        if (entity instanceof Player actor && actor.isAlive() && !actor.isSpectator() && actor.getUUID().equals(strike.uuid())) {
            var kind = strike.toolId() < 0 ? null : BuiltInRegistries.ITEM.byId(strike.toolId());
            if (strike.toolId() >= 0 && (kind == null || BuiltInRegistries.ITEM.getId(kind) != strike.toolId())) {
                return;
            }
            ((Actor) actor).kaleido$startPress(strike.sequence(), kind == null ? ItemStack.EMPTY : kind.getDefaultInstance());
        }
    }

    public static void submit(OilPressMotion.ToolPose tool, ItemStackRenderState item, PoseStack stack, SubmitNodeCollector nodes, int light, int outline) {
        stack.pushPose();
        try {
            stack.translate(tool.x(), tool.y(), tool.z());
            stack.mulPose(Axis.XP.rotationDegrees(tool.xRot()));
            stack.mulPose(Axis.YP.rotationDegrees(180F));
            stack.scale(tool.scale(), tool.scale(), tool.scale());
            item.submit(stack, nodes, light, OverlayTexture.NO_OVERLAY, outline);
        } finally {
            stack.popPose();
        }
    }
}
