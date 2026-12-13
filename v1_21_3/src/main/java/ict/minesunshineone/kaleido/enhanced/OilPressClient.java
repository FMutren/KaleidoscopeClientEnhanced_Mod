package ict.minesunshineone.kaleido.enhanced;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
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
        void kaleido$pressTime(float time);
        ItemStack kaleido$pressTool();
        void kaleido$pressTool(ItemStack tool);
        BakedModel kaleido$pressModel();
        void kaleido$pressModel(BakedModel model);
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

    public static void renderTool(ItemInHandRenderer renderer, LivingEntity entity, OilPressMotion.ToolPose toolPose,
                                  ItemStack item, PoseStack stack, MultiBufferSource buffer, int light) {
        stack.pushPose();
        try {
            stack.translate(toolPose.x(), toolPose.y(), toolPose.z());
            stack.mulPose(Axis.XP.rotationDegrees(toolPose.xRot()));
            stack.mulPose(Axis.YP.rotationDegrees(180.0F));
            stack.scale(toolPose.scale(), toolPose.scale(), toolPose.scale());
            renderer.renderItem(entity, item, ItemDisplayContext.FIXED, false, stack, buffer, light);
        } finally {
            stack.popPose();
        }
    }

    public static void renderThirdPersonTool(OilPressMotion.ToolPose toolPose, ItemStack item, BakedModel model,
                                             PoseStack stack, MultiBufferSource buffer, int light) {
        stack.pushPose();
        try {
            stack.translate(toolPose.x(), toolPose.y(), toolPose.z());
            stack.mulPose(Axis.XP.rotationDegrees(toolPose.xRot()));
            stack.mulPose(Axis.YP.rotationDegrees(180.0F));
            stack.scale(toolPose.scale(), toolPose.scale(), toolPose.scale());
            Minecraft.getInstance().getItemRenderer().render(
                    item, ItemDisplayContext.FIXED, false, stack, buffer, light, OverlayTexture.NO_OVERLAY, model);
        } finally {
            stack.popPose();
        }
    }
}
