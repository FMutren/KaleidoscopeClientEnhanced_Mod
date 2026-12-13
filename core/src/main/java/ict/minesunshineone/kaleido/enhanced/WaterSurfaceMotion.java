package ict.minesunshineone.kaleido.enhanced;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.ref.WeakReference;

public final class WaterSurfaceMotion {
    private static WeakReference<ClientPacketListener> acknowledged = new WeakReference<>(null);
    private static final int[][] OFFSETS = {
            {1, 0, 1}, {1, 0, 0}, {1, -1, 0}, {1, 0, -1},
            {0, 0, 1}, {0, 0, 0}, {0, -1, 0}, {0, 0, -1},
            {-1, 0, 1}, {-1, 0, 0}, {-1, -1, 0}, {-1, 0, -1}
    };

    private WaterSurfaceMotion() { }

    public static void offer(ClientPacketListener listener, EnhancedPayloads packet) {
        byte[] data = packet.data();
        if (data == null || data.length != 0 || Minecraft.getInstance().getConnection() != listener || acknowledged.get() == listener) {
            return;
        }
        acknowledged = new WeakReference<>(listener);
        listener.send(new ServerboundCustomPayloadPacket(new DiscardedPayload(packet.type().id())));
    }

    public static void clear(ClientPacketListener listener) {
        if (listener == null || acknowledged.get() == listener) {
            acknowledged.clear();
        }
    }

    public static Vec3 collide(Entity actor, Vec3 movement) {
        if (movement.y > 0 || actor.isShiftKeyDown() || !UnifiedTrackedEffect.CAPTAIN.active(actor)) {
            return movement;
        }
        Level level = actor.level();
        BlockPos source = actor.blockPosition();
        VoxelShape bounds = Shapes.create(actor.getBoundingBox().inflate(0.5));
        double y = movement.y;
        for (int[] offset : OFFSETS) {
            BlockPos pos = source.offset(offset[0], offset[1], offset[2]);
            FluidState fluid = level.getFluidState(pos);
            if (fluid.isEmpty() || !fluid.is(FluidTags.WATER)) {
                continue;
            }
            VoxelShape shifted = Shapes.block().move(pos.getX(), pos.getY() + fluid.getOwnHeight(), pos.getZ());
            if (Shapes.joinIsNotEmpty(shifted, bounds, BooleanOp.AND)) {
                y = Math.max(y, shifted.max(Direction.Axis.Y) - actor.getY() - 1.0);
            }
        }
        if (y <= movement.y) {
            return movement;
        }
        actor.fallDistance = 0;
        actor.setOnGround(true);
        return new Vec3(movement.x, y, movement.z);
    }
}
