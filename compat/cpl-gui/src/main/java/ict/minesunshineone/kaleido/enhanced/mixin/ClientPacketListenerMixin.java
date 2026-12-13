package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.BlockHudOverlay;
import ict.minesunshineone.kaleido.enhanced.BlockShapeGate;
import ict.minesunshineone.kaleido.enhanced.BoatingMasterClientEffect;
import ict.minesunshineone.kaleido.enhanced.CaptainClientPrediction;
import ict.minesunshineone.kaleido.enhanced.CustomEffectHud;
import ict.minesunshineone.kaleido.enhanced.EnhancedHandshake;
import ict.minesunshineone.kaleido.enhanced.EnhancedPayloads;
import ict.minesunshineone.kaleido.enhanced.FlatulenceClientEffect;
import ict.minesunshineone.kaleido.enhanced.GlasswareShapeConnection;
import ict.minesunshineone.kaleido.enhanced.HotFoodGuiBadgeCache;
import ict.minesunshineone.kaleido.enhanced.McCompat;
import ict.minesunshineone.kaleido.enhanced.MultiJumpClientPrediction;
import ict.minesunshineone.kaleido.enhanced.NumbClientPrediction;
import ict.minesunshineone.kaleido.enhanced.OhhYeYeClientEffect;
import ict.minesunshineone.kaleido.enhanced.OilPressClient;
import ict.minesunshineone.kaleido.enhanced.PaintingShapeConnection;
import ict.minesunshineone.kaleido.enhanced.ShakerUseOverlay;
import ict.minesunshineone.kaleido.enhanced.SkewerHudOverlay;
import ict.minesunshineone.kaleido.enhanced.SkewerLocalAudio;
import ict.minesunshineone.kaleido.enhanced.TipsyClientPrediction;
import ict.minesunshineone.kaleido.enhanced.TreasureSenseClientEffect;
import ict.minesunshineone.kaleido.enhanced.TundraClientPrediction;
import ict.minesunshineone.kaleido.enhanced.UnifiedTrackedEffect;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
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
abstract class ClientPacketListenerMixin implements PaintingShapeConnection, GlasswareShapeConnection {
    @Unique private int kaleido$paintingMask;
    @Unique private boolean kaleido$hasPaintingMask;
    @Unique private int kaleido$glasswareCarrierId;

    @Override
    public int kaleido$paintingShapeMask() {
        return this.kaleido$paintingMask;
    }

    @Override
    public int kaleido$glasswareCarrier() {
        return this.kaleido$glasswareCarrierId;
    }

    @Inject(method = "handleUpdateTags", at = @At("RETURN"))
    private void kaleido$receiveTags(ClientboundUpdateTagsPacket packet, CallbackInfo ci) {
        TundraClientPrediction.receive((ClientPacketListener) (Object) this, packet);
    }

    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", at = @At("HEAD"), cancellable = true)
    private void kaleido$receivePayload(CustomPacketPayload payload, CallbackInfo ci) {
        if (!(payload instanceof EnhancedPayloads pkt)) {
            return;
        }
        ClientPacketListener listener = (ClientPacketListener) (Object) this;
        var type = pkt.type();
        byte[] data = pkt.data();

        if (type == EnhancedPayloads.NO_HUD) {
            EnhancedHandshake.receiveOptions(listener, data);
        } else if (type == EnhancedPayloads.CLIENT_ENHANCED) {
            EnhancedHandshake.receiveOffer(listener, data);
        } else if (type == EnhancedPayloads.EFFECT_SYNC) {
            CustomEffectHud.receiveSync(listener, data);
        } else if (type == EnhancedPayloads.BLOCK_HUD) {
            BlockHudOverlay.receive(listener, data);
        } else if (type == EnhancedPayloads.SHAKER_USE) {
            ShakerUseOverlay.receive(listener, data);
        } else if (type == EnhancedPayloads.FLATULENCE_SELF) {
            UnifiedTrackedEffect.FLATULENCE_SELF.receive(listener, data);
        } else if (type == EnhancedPayloads.TRASH_CAN_SEAT) {
            UnifiedTrackedEffect.TRASH_CAN_SEAT.receive(listener, data);
        } else if (type == EnhancedPayloads.NUMB_TRACKED) {
            UnifiedTrackedEffect.NUMB_TRACKED.receive(listener, data);
        } else if (type == EnhancedPayloads.OHH_YE_YE) {
            UnifiedTrackedEffect.OHH_YE_YE.receive(listener, data);
        } else if (type == EnhancedPayloads.TREASURE_SENSE) {
            TreasureSenseClientEffect.receive(listener, data);
        } else if (type == EnhancedPayloads.HOSTILE_DETECTION) {
            UnifiedTrackedEffect.HOSTILE_DETECTION.receive(listener, data);
        } else if (type == EnhancedPayloads.BOATING_MASTER) {
            BoatingMasterClientEffect.receive(listener, data);
        } else if (type == EnhancedPayloads.GHOST_SELF) {
            UnifiedTrackedEffect.GHOST_SELF.receive(listener, data);
        } else if (type == EnhancedPayloads.TUNDRA_TRACKED) {
            TundraClientPrediction.receiveTracked(listener, data);
        } else if (type == EnhancedPayloads.GRASS_STEALTH) {
            UnifiedTrackedEffect.GRASS_STEALTH.receive(listener, data);
        } else if (type == EnhancedPayloads.NUMB_SELF) {
            NumbClientPrediction.receiveSelf(listener, data);
        } else if (type == EnhancedPayloads.TIPSY_TRACKED) {
            UnifiedTrackedEffect.TIPSY.receive(listener, data);
        } else if (type == EnhancedPayloads.OIL_PRESS) {
            OilPressClient.receive(listener, data);
        } else if (type == EnhancedPayloads.PAINTING_SHAPES) {
            this.kaleido$hasPaintingMask = true;
            this.kaleido$paintingMask = data != null && data.length == 1 && (data[0] & ~0x3f) == 0 ? data[0] : 0;
            BlockShapeGate.update(this.kaleido$paintingMask, this.kaleido$glasswareCarrierId);
        } else if (type == EnhancedPayloads.WET_FLOOR_PAINTING) {
            if (!this.kaleido$hasPaintingMask) {
                this.kaleido$paintingMask = data != null && data.length == 1 && data[0] == 1 ? 1 : 0;
                BlockShapeGate.update(this.kaleido$paintingMask, this.kaleido$glasswareCarrierId);
            }
        } else if (type == EnhancedPayloads.TROPICAL) {
            UnifiedTrackedEffect.TROPICAL.receive(listener, data);
        } else if (type == EnhancedPayloads.LAVA_SWIM) {
            UnifiedTrackedEffect.LAVA_SWIM.receive(listener, data);
        } else if (type == EnhancedPayloads.DREAM) {
            UnifiedTrackedEffect.DREAM.receive(listener, data);
        } else if (type == EnhancedPayloads.CAPTAIN) {
            UnifiedTrackedEffect.CAPTAIN.receive(listener, data);
        } else if (type == EnhancedPayloads.CAPTAIN_OFFER) {
            CaptainClientPrediction.offer(listener, data);
        } else if (type == EnhancedPayloads.REVERSE_GRAVITY) {
            UnifiedTrackedEffect.REVERSE_GRAVITY.receive(listener, data);
        } else if (type == EnhancedPayloads.LIQUOR_MOTION_OFFER) {
            MultiJumpClientPrediction.offer(listener, data);
        } else if (type == EnhancedPayloads.MULTI_JUMP) {
            MultiJumpClientPrediction.receive(listener, data);
        } else if (type == EnhancedPayloads.CHEF_APPEARANCE) {
            UnifiedTrackedEffect.CHEF_APPEARANCE.receive(listener, data);
        } else if (type == EnhancedPayloads.GLASSWARE_SHAPE) {
            this.kaleido$glasswareCarrierId = EnhancedWire.glasswareCarrier(data);
            BlockShapeGate.update(this.kaleido$paintingMask, this.kaleido$glasswareCarrierId);
        }
        ci.cancel();
    }

    @Inject(method = "setActionBarText", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V"),
            cancellable = true)
    private void kaleido$separateSkewerHud(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
        if (SkewerHudOverlay.receive((ClientPacketListener) (Object) this, packet.text())) {
            ci.cancel();
        }
    }

    @Inject(method = "handleRemoveEntities", at = @At("RETURN"))
    private void kaleido$forgetEntities(ClientboundRemoveEntitiesPacket packet, CallbackInfo ci) {
        ClientPacketListener listener = (ClientPacketListener) (Object) this;
        IntList ids = McCompat.removedEntityIds(packet);
        UnifiedTrackedEffect.forget(listener, ids);
        for (int i = 0; i < ids.size(); i++) {
            TundraClientPrediction.forget(listener, ids.getInt(i));
        }
        SkewerLocalAudio.remove(ids);
    }

    @Inject(method = {"handleRespawn", "clearLevel"}, at = @At("RETURN"))
    private void kaleido$levelChanged(CallbackInfo ci) {
        ClientPacketListener listener = (ClientPacketListener) (Object) this;
        UnifiedTrackedEffect.levelChanged(listener);
        MultiJumpClientPrediction.levelChanged(listener);
        BlockHudOverlay.clear(listener);
        ShakerUseOverlay.clear(listener);
        TreasureSenseClientEffect.clear(listener);
        if (listener.getLevel() == null) {
            this.kaleido$glasswareCarrierId = 0;
            this.kaleido$paintingMask = 0;
            this.kaleido$hasPaintingMask = false;
            BlockShapeGate.reset();
            EnhancedHandshake.clear(listener);
            CustomEffectHud.clear(listener);
            BoatingMasterClientEffect.clear(listener);
            CaptainClientPrediction.clear(listener);
            TundraClientPrediction.clear();
            NumbClientPrediction.clear();
            TipsyClientPrediction.reset();
            FlatulenceClientEffect.reset();
            OhhYeYeClientEffect.clear();
            SkewerHudOverlay.clear();
            SkewerLocalAudio.clear(Minecraft.getInstance().getSoundManager());
            HotFoodGuiBadgeCache.clear();
        }
    }
}
