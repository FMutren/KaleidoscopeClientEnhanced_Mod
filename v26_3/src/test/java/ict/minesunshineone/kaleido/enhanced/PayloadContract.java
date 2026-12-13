package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.CapabilityBindings;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;

/** Packet order, dispatch, size bounds and fallback delegation against Mojang's actual gameplay codec. */
public final class PayloadContract {
    private PayloadContract() { }

    public static void main(String[] args) {
        var types = new ArrayList<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>>();
        EnhancedPayloads.registerAll(types);
        var codec = CustomPacketPayload.codec(EnhancedPayloads.extensions(id -> DiscardedPayload.codec(id, 4096)), types);
        var session = new CapabilityBindings(Set.of("motion/offer", "motion/jumps"));
        var table = (EnhancedPayloads) read(codec, "ict_kaleidoscope:capabilities/v1",
                "motion/offer=sample/offer\nmotion/jumps=sample/jumps".getBytes(StandardCharsets.US_ASCII));
        var offer = (EnhancedPayloads) read(codec, "ict_kaleidoscope:sample/offer", new byte[0]);
        var update = (EnhancedPayloads) read(codec, "ict_kaleidoscope:sample/jumps", new byte[4]);
        check(EnhancedPayloads.route(session, offer) == null, "unadvertised offer");
        check(EnhancedPayloads.route(session, table) == null, "manifest is not an effect");
        check(EnhancedPayloads.route(session, offer) == EnhancedPayloads.MOTION_OFFER, "offer route");
        check(offer.type().id().getPath().equals("sample/offer"), "ACK must retain actual request ID");
        check(EnhancedPayloads.route(session, update) == EnhancedPayloads.MULTI_JUMP, "update route");
        check(read(codec, "example:sample/offer", new byte[0]) instanceof DiscardedPayload, "other namespaces");
        var large = (EnhancedPayloads) read(codec, "ict_kaleidoscope:sample/jumps", new byte[4097]);
        check(large.data() == null, "oversized extension");
        var normal = (EnhancedPayloads) read(codec, "ict_kaleidoscope:client_enhanced/v1", new byte[0]);
        check(EnhancedPayloads.route(session, normal) == EnhancedPayloads.CLIENT_ENHANCED, "standard channel");
        String oilOffer = "ict_kaleidoscope:oil_motion/offer/v1";
        String oilSelf = "ict_kaleidoscope:oil_motion/self/v1";
        var request = (EnhancedPayloads) read(codec, oilOffer, new byte[0]);
        check(EnhancedPayloads.route(session, request) == EnhancedPayloads.OIL_OFFER
                && request.data().length == 0 && request.type().id().toString().equals(oilOffer), "oil offer/ACK ID");
        check(((EnhancedPayloads) read(codec, oilOffer, new byte[1])).data() == null, "bad oil offer");
        var oil = (EnhancedPayloads) read(codec, oilSelf, new byte[20]);
        check(EnhancedPayloads.route(session, oil) == EnhancedPayloads.OIL_SELF && oil.data().length == 20, "oil cell");
        check(((EnhancedPayloads) read(codec, oilSelf, new byte[0])).data().length == 0, "oil exit");
        check(((EnhancedPayloads) read(codec, oilSelf, new byte[19])).data() == null
                && ((EnhancedPayloads) read(codec, oilSelf, new byte[21])).data() == null, "oil length bounds");
        System.out.println("PayloadContract: ALL PASSED");
    }

    private static CustomPacketPayload read(StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload> codec,
                                            String id, byte[] data) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buf.writeIdentifier(Identifier.parse(id));
            buf.writeBytes(data);
            var packet = codec.decode(buf);
            check(!buf.isReadable(), "frame consumed");
            return packet;
        } finally {
            buf.release();
        }
    }

    private static void check(boolean passed, String label) {
        if (!passed) throw new AssertionError(label);
    }
}
