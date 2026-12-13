package ict.minesunshineone.kaleido.enhanced.mixin;

import ict.minesunshineone.kaleido.enhanced.BlockShapeGate;
import ict.minesunshineone.kaleido.enhanced.GlasswareShapeConnection;
import ict.minesunshineone.kaleido.enhanced.McCompat;
import ict.minesunshineone.kaleido.enhanced.PaintingShapeConnection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unified Tavern painting shapes + WorldLiquor glassware carrier shapes on BlockStateBase. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockShapeMixin {
    @Unique private static final VoxelShape kaleido$floor = Block.box(1, 0, 1, 15, 1, 15);
    @Unique private static final VoxelShape kaleido$ceiling = Block.box(1, 15, 1, 15, 16, 15);
    @Unique private static final VoxelShape kaleido$north = Block.box(1, 1, 15, 15, 15, 16);
    @Unique private static final VoxelShape kaleido$south = Block.box(1, 1, 0, 15, 15, 1);
    @Unique private static final VoxelShape kaleido$west = Block.box(15, 1, 1, 16, 15, 15);
    @Unique private static final VoxelShape kaleido$east = Block.box(0, 1, 1, 1, 15, 15);
    @Unique private static final VoxelShape kaleido$glassware = Block.box(4, 0, 4, 12, 10, 12);

    @Unique
    private VoxelShape kaleido$painting(BlockGetter level) {
        if (!BlockShapeGate.isActive() || !(level instanceof ClientLevel)) {
            return null;
        }
        BlockState state = (BlockState) (Object) this;
        if (!state.is(Blocks.IRON_TRAPDOOR) || !state.getValue(TrapDoorBlock.POWERED)) {
            return null;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || level != client.level || !(client.getConnection() instanceof PaintingShapeConnection scope)) {
            return null;
        }
        int mask = scope.kaleido$paintingShapeMask();
        if (mask == 0) {
            return null;
        }
        Direction facing = state.getValue(TrapDoorBlock.FACING);
        boolean top = state.getValue(TrapDoorBlock.HALF) == Half.TOP;
        boolean wet = state.getValue(TrapDoorBlock.WATERLOGGED);
        if (state.getValue(TrapDoorBlock.OPEN)) {
            if (!top || (mask & (wet ? 16 : 32)) == 0) {
                return null;
            }
            return switch (facing) {
                case NORTH -> kaleido$north;
                case SOUTH -> kaleido$south;
                case WEST -> kaleido$west;
                case EAST -> kaleido$east;
                default -> null;
            };
        }
        if (facing != Direction.EAST) {
            return null;
        }
        if (top) {
            return (mask & (wet ? 4 : 8)) != 0 ? kaleido$ceiling : null;
        }
        return (mask & (wet ? 1 : 2)) != 0 ? kaleido$floor : null;
    }

    @Unique
    private boolean kaleido$isGlassware(BlockGetter level) {
        if (!BlockShapeGate.isActive() || !(level instanceof ClientLevel)) {
            return false;
        }
        int carrier = McCompat.glasswareCarrierType((BlockState) (Object) this);
        if (carrier == 0) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        return client != null && level == client.level && client.getConnection() instanceof GlasswareShapeConnection scope
                && scope.kaleido$glasswareCarrier() == carrier;
    }

    @Inject(method = {
            "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
    }, at = @At("HEAD"), cancellable = true)
    private void kaleido$customShape(BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!BlockShapeGate.isActive()) {
            return;
        }
        VoxelShape painting = kaleido$painting(level);
        if (painting != null) {
            cir.setReturnValue(painting);
        } else if (kaleido$isGlassware(level)) {
            cir.setReturnValue(kaleido$glassware);
        }
    }

    @Inject(method = {
            "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            "getBlockSupportShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
    }, at = @At("HEAD"), cancellable = true)
    private void kaleido$customCachedShape(BlockGetter level, BlockPos pos, CallbackInfoReturnable<VoxelShape> cir) {
        if (!BlockShapeGate.isActive()) {
            return;
        }
        VoxelShape painting = kaleido$painting(level);
        if (painting != null) {
            cir.setReturnValue(painting);
        } else if (kaleido$isGlassware(level)) {
            cir.setReturnValue(kaleido$glassware);
        }
    }

    @Inject(method = "isCollisionShapeFullBlock", at = @At("HEAD"), cancellable = true)
    private void kaleido$notFull(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (BlockShapeGate.isActive() && (kaleido$painting(level) != null || kaleido$isGlassware(level))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/SupportType;)Z",
            at = @At("HEAD"), cancellable = true)
    private void kaleido$paintingSturdy(BlockGetter level, BlockPos pos, Direction direction, net.minecraft.world.level.block.SupportType support, CallbackInfoReturnable<Boolean> cir) {
        if (BlockShapeGate.isActive() && kaleido$painting(level) != null) {
            cir.setReturnValue(support.isSupporting((BlockState) (Object) this, level, pos, direction));
        }
    }

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void kaleido$paintingHardness(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (BlockShapeGate.isActive() && kaleido$painting(level) != null) {
            cir.setReturnValue(0.8F);
        }
    }

    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void kaleido$paintingProgress(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (BlockShapeGate.isActive() && kaleido$painting(level) != null) {
            cir.setReturnValue(player.getDestroySpeed(Blocks.STRUCTURE_VOID.defaultBlockState()) / 0.8F / 30.0F);
        }
    }
}
