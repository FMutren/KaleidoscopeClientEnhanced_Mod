package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import ict.minesunshineone.kaleido.enhanced.wire.OilPressMotion;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Unified registry of all ict_kaleidoscope:* S2C CustomPacketPayload types & codecs. */
public record EnhancedPayloads(Type<EnhancedPayloads> type, byte[] data) implements CustomPacketPayload {
    // Existing public channels (7)
    public static final Type<EnhancedPayloads> TUNDRA_TRACKED = type(EnhancedWire.TUNDRA_TRACKED_CHANNEL);
    public static final Type<EnhancedPayloads> GRASS_STEALTH = type(EnhancedWire.GRASS_STEALTH_CHANNEL);
    public static final Type<EnhancedPayloads> NUMB_SELF = type(EnhancedWire.NUMB_SELF_CHANNEL);
    public static final Type<EnhancedPayloads> TIPSY_TRACKED = type(EnhancedWire.TIPSY_TRACKED_CHANNEL);
    public static final Type<EnhancedPayloads> WET_FLOOR_PAINTING = type(EnhancedWire.WET_FLOOR_PAINTING_CHANNEL);
    public static final Type<EnhancedPayloads> PAINTING_SHAPES = type(EnhancedWire.PAINTING_SHAPES_CHANNEL);
    public static final Type<EnhancedPayloads> OIL_PRESS = type(OilPressMotion.CHANNEL);

    // Existing private channels (10)
    public static final Type<EnhancedPayloads> TROPICAL = type(EnhancedWire.TROPICAL_CHANNEL);
    public static final Type<EnhancedPayloads> LAVA_SWIM = type(EnhancedWire.LAVA_SWIM_CHANNEL);
    public static final Type<EnhancedPayloads> DREAM = type(EnhancedWire.DREAM_CHANNEL);
    public static final Type<EnhancedPayloads> CAPTAIN = type(EnhancedWire.CAPTAIN_CHANNEL);
    public static final Type<EnhancedPayloads> CAPTAIN_OFFER = type(EnhancedWire.CAPTAIN_OFFER_CHANNEL);
    public static final Type<EnhancedPayloads> REVERSE_GRAVITY = type(EnhancedWire.REVERSE_GRAVITY_CHANNEL);
    public static final Type<EnhancedPayloads> LIQUOR_MOTION_OFFER = type(EnhancedWire.LIQUOR_MOTION_OFFER_CHANNEL);
    public static final Type<EnhancedPayloads> MULTI_JUMP = type(EnhancedWire.MULTI_JUMP_CHANNEL);
    public static final Type<EnhancedPayloads> CHEF_APPEARANCE = type(EnhancedWire.CHEF_APPEARANCE_CHANNEL);
    public static final Type<EnhancedPayloads> GLASSWARE_SHAPE = type(EnhancedWire.GLASSWARE_SHAPE_CHANNEL);

    // New enhanced v1 channels (13)
    public static final Type<EnhancedPayloads> CLIENT_ENHANCED = type(EnhancedWire.CLIENT_ENHANCED_CHANNEL);
    public static final Type<EnhancedPayloads> NO_HUD = type(EnhancedWire.NO_HUD_CHANNEL);
    public static final Type<EnhancedPayloads> EFFECT_SYNC = type(EnhancedWire.EFFECT_SYNC_CHANNEL);
    public static final Type<EnhancedPayloads> BLOCK_HUD = type(EnhancedWire.BLOCK_HUD_CHANNEL);
    public static final Type<EnhancedPayloads> FLATULENCE_SELF = type(EnhancedWire.FLATULENCE_SELF_CHANNEL);
    public static final Type<EnhancedPayloads> TRASH_CAN_SEAT = type(EnhancedWire.TRASH_CAN_SEAT_CHANNEL);
    public static final Type<EnhancedPayloads> NUMB_TRACKED = type(EnhancedWire.NUMB_TRACKED_CHANNEL);
    public static final Type<EnhancedPayloads> SHAKER_USE = type(EnhancedWire.SHAKER_USE_CHANNEL);
    public static final Type<EnhancedPayloads> OHH_YE_YE = type(EnhancedWire.OHH_YE_YE_CHANNEL);
    public static final Type<EnhancedPayloads> TREASURE_SENSE = type(EnhancedWire.TREASURE_SENSE_CHANNEL);
    public static final Type<EnhancedPayloads> HOSTILE_DETECTION = type(EnhancedWire.HOSTILE_DETECTION_CHANNEL);
    public static final Type<EnhancedPayloads> BOATING_MASTER = type(EnhancedWire.BOATING_MASTER_CHANNEL);
    public static final Type<EnhancedPayloads> GHOST_SELF = type(EnhancedWire.GHOST_SELF_CHANNEL);

    public static void registerAll(List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> target) {
        // Existing public
        addTracked(target, TUNDRA_TRACKED);
        addTracked(target, GRASS_STEALTH);
        addTracked(target, NUMB_SELF);
        addTracked(target, TIPSY_TRACKED);
        addFixed(target, WET_FLOOR_PAINTING, 1, false);
        addFixed(target, PAINTING_SHAPES, 1, false);
        addFixed(target, OIL_PRESS, OilPressMotion.WIRE_BYTES, false);

        // Existing private
        addTracked(target, TROPICAL);
        addTracked(target, LAVA_SWIM);
        addTracked(target, DREAM);
        addTracked(target, CAPTAIN);
        addFixed(target, CAPTAIN_OFFER, EnhancedWire.TRACKED_BYTES, true);
        addTracked(target, REVERSE_GRAVITY);
        addFixed(target, LIQUOR_MOTION_OFFER, 0, false);
        addFixed(target, MULTI_JUMP, Integer.BYTES, false);
        addTracked(target, CHEF_APPEARANCE);
        addFixed(target, GLASSWARE_SHAPE, 1, false);

        // New enhanced v1
        addFixed(target, CLIENT_ENHANCED, 0, false);
        addFixed(target, NO_HUD, 0, false);
        addVariable(target, EFFECT_SYNC);
        addVariable(target, BLOCK_HUD);
        addTracked(target, FLATULENCE_SELF);
        addTracked(target, TRASH_CAN_SEAT);
        addTracked(target, NUMB_TRACKED);
        addFixed(target, SHAKER_USE, EnhancedWire.SHAKER_USE_BYTES, true);
        addTracked(target, OHH_YE_YE);
        addVariable(target, TREASURE_SENSE);
        addTracked(target, HOSTILE_DETECTION);
        addFixed(target, BOATING_MASTER, Integer.BYTES, true);
        addTracked(target, GHOST_SELF);
    }

    private static Type<EnhancedPayloads> type(String path) {
        return new Type<>(ResourceLocation.fromNamespaceAndPath(EnhancedWire.NAMESPACE, path));
    }

    private static void addTracked(List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> target,
                                   Type<EnhancedPayloads> type) {
        addFixed(target, type, EnhancedWire.TRACKED_BYTES, true);
    }

    private static void addFixed(List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> target,
                                 Type<EnhancedPayloads> type, int bytes, boolean allowReset) {
        StreamCodec<FriendlyByteBuf, EnhancedPayloads> codec = CustomPacketPayload.codec(
                (payload, buffer) -> buffer.writeBytes(payload.data),
                buffer -> {
                    int length = buffer.readableBytes();
                    if (length != bytes && !(length == 0 && allowReset)) {
                        buffer.skipBytes(length);
                        return new EnhancedPayloads(type, null);
                    }
                    byte[] body = new byte[length];
                    buffer.readBytes(body);
                    return new EnhancedPayloads(type, body);
                }
        );
        target.add(new CustomPacketPayload.TypeAndCodec<>(type, codec));
    }

    private static void addVariable(List<CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, ?>> target,
                                    Type<EnhancedPayloads> type) {
        StreamCodec<FriendlyByteBuf, EnhancedPayloads> codec = CustomPacketPayload.codec(
                (payload, buffer) -> buffer.writeBytes(payload.data),
                buffer -> {
                    int length = buffer.readableBytes();
                    if (length > EnhancedWire.MAX_VARIABLE_PAYLOAD_BYTES) {
                        buffer.skipBytes(length);
                        return new EnhancedPayloads(type, null);
                    }
                    byte[] body = new byte[length];
                    buffer.readBytes(body);
                    return new EnhancedPayloads(type, body);
                }
        );
        target.add(new CustomPacketPayload.TypeAndCodec<>(type, codec));
    }
}
