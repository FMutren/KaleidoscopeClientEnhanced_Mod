package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.ClientPacketRouter;
import ict.minesunshineone.kaleido.enhanced.GlasswareShapeConnection;
import ict.minesunshineone.kaleido.enhanced.OilClientPrediction;
import ict.minesunshineone.kaleido.enhanced.PaintingShapeConnection;
import ict.minesunshineone.kaleido.enhanced.SectionShapeClient;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shared ClientPacketListenerMixin for MC 1.21.1-26.1 (Gui.setOverlayMessage, zero @Redirect). */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin implements PaintingShapeConnection, GlasswareShapeConnection,
        OilClientPrediction.Connection, SectionShapeClient.Connection {
    @Unique private final ClientPacketRouter kaleido$router = new ClientPacketRouter((ClientPacketListener) (Object) this);

    @Override
    public OilClientPrediction kaleido$oilMotion() {
        return this.kaleido$router.oilMotion();
    }

    @Override
    public SectionShapeClient kaleido$sectionShapes() {
        return this.kaleido$router.sectionShapes();
    }

    @Override
    public int kaleido$paintingShapeMask() {
        return this.kaleido$router.paintingShapeMask();
    }

    @Override
    public int kaleido$glasswareCarrier() {
        return this.kaleido$router.glasswareCarrier();
    }

    @Inject(method = "handleUpdateTags", at = @At("RETURN"))
    private void kaleido$receiveTags(ClientboundUpdateTagsPacket packet, CallbackInfo ci) {
        this.kaleido$router.receiveTags(packet);
    }

    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", at = @At("HEAD"), cancellable = true)
    private void kaleido$receivePayload(CustomPacketPayload payload, CallbackInfo ci) {
        if (this.kaleido$router.receivePayload(payload)) {
            ci.cancel();
        }
    }

    @Inject(method = "setActionBarText", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V"),
            cancellable = true)
    private void kaleido$separateSkewerHud(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
        if (this.kaleido$router.receiveActionBar(packet)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleRemoveEntities", at = @At("RETURN"))
    private void kaleido$forgetEntities(ClientboundRemoveEntitiesPacket packet, CallbackInfo ci) {
        this.kaleido$router.forgetEntities(packet);
    }

    @Inject(method = {"handleRespawn", "clearLevel"}, at = @At("RETURN"))
    private void kaleido$levelChanged(CallbackInfo ci) {
        this.kaleido$router.levelChanged();
    }
}
