package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.EnhancedPayloads;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

@Mixin(ClientboundCustomPayloadPacket.class)
abstract class PayloadCodecMixin {
    @ModifyArg(method = "<clinit>", index = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;codec(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$FallbackProvider;Ljava/util/List;)Lnet/minecraft/network/codec/StreamCodec;"))
    private static CustomPacketPayload.FallbackProvider<RegistryFriendlyByteBuf> kaleido$extensions(
            CustomPacketPayload.FallbackProvider<RegistryFriendlyByteBuf> vanilla) {
        return EnhancedPayloads.extensions(vanilla);
    }

    @ModifyArg(method = "<clinit>", index = 1, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;codec(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$FallbackProvider;Ljava/util/List;)Lnet/minecraft/network/codec/StreamCodec;"))
    private static List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> kaleido$registerCodecs(
            List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> vanilla) {
        List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> types = new ArrayList<>(vanilla);
        EnhancedPayloads.registerAll(types);
        return types;
    }
}
