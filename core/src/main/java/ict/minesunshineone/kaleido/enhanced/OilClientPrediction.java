package ict.minesunshineone.kaleido.enhanced;

import ict.minesunshineone.kaleido.enhanced.wire.OilMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** No global fluid/tag changes: only the local actor's input, jump and travel call sites opt in. */
public final class OilClientPrediction {
    public interface Connection {
        OilClientPrediction kaleido$oilMotion();
    }

    private final OilMotion motion = new OilMotion();
    private LocalPlayer recipient;
    private int step;
    private double depth;

    void offer(ClientPacketListener listener, byte[] data) {
        if (motion.offer(EnhancedHandshake.isConnected(listener), data)) {
            listener.send(new ServerboundCustomPayloadPacket(new DiscardedPayload(EnhancedPayloads.OIL_OFFER.id())));
        }
    }

    void receive(ClientPacketListener listener, byte[] data) {
        reset(false);
        LocalPlayer player = Minecraft.getInstance().player;
        if (!EnhancedHandshake.isConnected(listener) || player == null || player.connection != listener
                || player.level() != listener.getLevel()) return;
        motion.receive(data, player.tickCount, System.nanoTime());
        if (motion.hasContact()) recipient = player;
    }

    void reset(boolean disconnect) {
        motion.reset(disconnect);
        recipient = null;
        depth = 0;
    }

    private static OilClientPrediction current(Player actor) {
        if (!(actor instanceof LocalPlayer self) || !((Object) self.connection instanceof Connection connection)) return null;
        OilClientPrediction oil = connection.kaleido$oilMotion();
        if (oil.recipient != self) return null;
        Minecraft mc = Minecraft.getInstance();
        return mc.player == self && self.level() == mc.level && mc.getConnection() == self.connection
                && EnhancedHandshake.isConnected(self.connection)
                ? oil : null;
    }

    // LocalPlayer has sampled input before calling super.aiStep(). Pin one decision for both travel hooks.
    public static void beginStep(Player actor) {
        OilClientPrediction oil = current(actor);
        if (oil == null) return;
        BlockPos pos = actor.blockPosition();
        double depth = oil.motion.depth(actor.getId(), pos.getX(), pos.getY(), pos.getZ(), actor.getY(),
                actor.tickCount, System.nanoTime());
        if (depth <= 0 || !actor.isAlive() || actor.isSpectator() || actor.isPassenger() || actor.getAbilities().flying
                || actor.isFallFlying() || !actor.isAffectedByFluids() || actor.isInWater() || actor.isInLava()) {
            oil.reset(false);
            return;
        }
        // The pack renders all oil levels as light. This is a veto, never an oil detector.
        BlockState carrier = actor.level().getBlockState(pos);
        if (!carrier.is(Blocks.LIGHT) || !carrier.getFluidState().isEmpty()) {
            oil.reset(false);
            return;
        }
        if (oil.depth > 0 && oil.step == actor.tickCount) return;
        oil.step = actor.tickCount;
        oil.depth = depth;
        if (actor.isShiftKeyDown()) {
            actor.setDeltaMovement(actor.getDeltaMovement().add(0, -OilMotion.IMPULSE, 0));
        }
    }

    public static boolean travel(Player actor) {
        OilClientPrediction oil = current(actor);
        return oil != null && oil.depth > 0 && oil.step == actor.tickCount;
    }

    /** Called only from the jumping && isAffectedByFluids branch. Leave shallow ground jumps to vanilla. */
    public static boolean jump(Player actor) {
        OilClientPrediction oil = current(actor);
        if (oil == null || oil.step != actor.tickCount
                || !OilMotion.fluidJump(oil.depth, actor.onGround(), actor.getFluidJumpThreshold())) return false;
        actor.setDeltaMovement(actor.getDeltaMovement().add(0, OilMotion.IMPULSE, 0));
        return true;
    }
}
