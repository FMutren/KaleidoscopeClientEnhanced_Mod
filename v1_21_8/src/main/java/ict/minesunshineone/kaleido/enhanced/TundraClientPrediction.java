package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.mixin.TagNetworkPayloadAccessor;
import ict.minesunshineone.kaleido.enhanced.wire.EnhancedWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Local prediction and per-entity state for Tundra Strider (MC 1.21.8). */
public final class TundraClientPrediction {
    private static final ResourceLocation ACTIVE = ResourceLocation.fromNamespaceAndPath(EnhancedWire.NAMESPACE, EnhancedWire.ACTIVE_TAG);
    private static final ResourceLocation SYNTHETIC_SNOW = ResourceLocation.fromNamespaceAndPath(EnhancedWire.NAMESPACE, EnhancedWire.SYNTHETIC_SNOW_TAG);
    private static final Map<Integer, UUID> TRACKED = new HashMap<>();
    private static WeakReference<ClientLevel> trackedWorld = new WeakReference<>(null);
    private static final EnhancedWire.Session SESSION = new EnhancedWire.Session();

    private TundraClientPrediction() { }

    public static void receive(ClientPacketListener listener, ClientboundUpdateTagsPacket packet) {
        var entityTypes = packet.getTags().get(Registries.ENTITY_TYPE);
        if (entityTypes == null) {
            return;
        }
        var tagMap = ((TagNetworkPayloadAccessor) (Object) entityTypes).kaleido$tags();
        Minecraft mc = Minecraft.getInstance();
        SESSION.accept(listener, mc.getConnection(), true, tagMap.get(ACTIVE),
                tagMap.get(SYNTHETIC_SNOW), BuiltInRegistries.ENTITY_TYPE.getId(EntityType.PLAYER));
    }

    public static void receiveTracked(ClientPacketListener listener, byte[] data) {
        Minecraft mc = Minecraft.getInstance();
        if (data == null || mc.getConnection() != listener || mc.level == null) {
            return;
        }
        if (trackedWorld.get() != mc.level) {
            TRACKED.clear();
            trackedWorld = new WeakReference<>(mc.level);
        }
        if (data.length == 0) {
            TRACKED.clear();
            return;
        }
        EnhancedWire.Tracked state = EnhancedWire.Tracked.read(data);
        if (state == null || !(mc.level.getEntity(state.entityId()) instanceof LivingEntity actor)
                || actor == mc.player || !actor.getUUID().equals(state.identity())) {
            return;
        }
        if (state.enabled()) {
            TRACKED.put(state.entityId(), state.identity());
        } else {
            TRACKED.remove(state.entityId(), state.identity());
        }
    }

    public static void forget(ClientPacketListener listener, int id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == listener && mc.level != null && trackedWorld.get() == mc.level) {
            TRACKED.remove(id);
        }
    }

    public static boolean hasEffect(Entity actor) {
        if (!(actor instanceof LivingEntity) || !actor.level().isClientSide()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || actor.level() != mc.level) {
            return false;
        }
        if (actor == mc.player) {
            return SESSION.enabled(mc.getConnection());
        }
        return trackedWorld.get() == mc.level && actor.getUUID().equals(TRACKED.get(actor.getId()));
    }

    public static boolean ignoreSyntheticSnow(Entity actor) {
        if (actor.getType() != EntityType.PLAYER || !actor.level().isClientSide()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && actor.level() == mc.level && actor != mc.player
                && SESSION.syntheticSnow(mc.getConnection());
    }

    public static Float factor(Entity actor) {
        if (!hasEffect(actor) || !actor.isAlive() || actor.isSpectator()) {
            return null;
        }
        var block = actor.level().getBlockState(actor.getBlockPosBelowThatAffectsMyMovement()).getBlock();
        if (block != Blocks.SNOW && block != Blocks.SNOW_BLOCK && block != Blocks.POWDER_SNOW && block != Blocks.PACKED_ICE
                && block != Blocks.ICE && block != Blocks.FROSTED_ICE && block != Blocks.BLUE_ICE) {
            return null;
        }
        return EnhancedWire.tundraSpeed(block.getFriction());
    }
}
