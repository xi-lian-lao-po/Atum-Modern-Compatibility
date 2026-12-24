package com.hp.sandbound;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

final class TempleLocks extends Block {
    static final BooleanProperty ACTIVE = BooleanProperty.create("activated");
    static final BooleanProperty SEALED = BooleanProperty.create("unbreakable");
    static final DirectionProperty FACE = BlockStateProperties.FACING;

    TempleLocks(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ACTIVE, false).setValue(SEALED, false).setValue(FACE, Direction.UP));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE, SEALED, FACE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACE, context.getClickedFace());
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACE, rotation.rotate(state.getValue(FACE)));
    }

    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACE)));
    }

    @Override public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(SEALED) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override public boolean isSignalSource(BlockState state) { return true; }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(ACTIVE) ? 15 : 0;
    }

    static String flame(BlockGetter level, BlockPos pos) {
        var id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        if (!id.getNamespace().equals("atum")) return null;
        String name = id.getPath();
        if (name.startsWith("wall_")) name = name.substring(5);
        if (name.equals("nebu_torch")) return "";
        return name.startsWith("torch_of_") ? name.substring(9) : null;
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos changed, boolean moved) {
        if (!(level instanceof ServerLevel)) return;
        Direction facing = state.getValue(FACE);
        boolean active = flame(level, pos.relative(facing)) != null;
        if (active == state.getValue(ACTIVE)) return;
        level.setBlockAndUpdate(pos, state.setValue(ACTIVE, active));
        if (!active || facing.getAxis().isVertical()) return;
        for (Direction across : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            var other = level.getBlockState(pos.relative(across, 3));
            if (!other.is(this) || !other.getValue(ACTIVE) || other.getValue(FACE) != facing) continue;
            var original = level.getBlockState(pos.relative(across)).getBlock();
            var key = BuiltInRegistries.BLOCK.getKey(original);
            if (!key.getNamespace().equals("atum") || !(key.getPath().startsWith("limestone")
                    || key.getPath().startsWith("alabaster") || key.getPath().startsWith("porphyry"))) continue;
            boolean clear = true;
            for (int i = 1; i <= 2; i++) for (int j = 0; j <= 1; j++) {
                var at = pos.relative(across, i).below(j);
                if (!level.getBlockState(at).is(original) || level.getBlockEntity(at) != null) clear = false;
            }
            if (!clear || original instanceof DoorBlock) continue;
            Block door = BuiltInRegistries.BLOCK.getOptional(OasisBlocks.key(key.getPath() + "_door"))
                    .filter(DoorBlock.class::isInstance).orElse(OasisBlocks.get("limestone_door"));
            for (int i = 1; i <= 2; i++) {
                BlockPos top = pos.relative(across, i);
                var half = door.defaultBlockState().setValue(DoorBlock.FACING, facing.getOpposite())
                        .setValue(DoorBlock.OPEN, true)
                        .setValue(DoorBlock.HINGE, (i == 1) == (across == facing.getClockWise()) ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
                level.setBlock(top.below(), half.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
                level.setBlock(top, half.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
            }
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.65F, 1.4F);
        }
    }

    static final class Brick extends Block implements Fallable {
        static final BooleanProperty FALLS=BooleanProperty.create("can_fall");
        Brick(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(SEALED, false).setValue(FALLS,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(SEALED,FALLS);
        }
        @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving) {
            if (state.getValue(FALLS)) level.scheduleTick(pos,this,2);
        }
        @Override public BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other) {
            if (side==Direction.DOWN && state.getValue(FALLS)) level.scheduleTick(pos,this,2);
            return state;
        }
        @Override public void tick(BlockState state,ServerLevel level,BlockPos pos,net.minecraft.util.RandomSource random) {
            if (state.getValue(FALLS) && !state.getValue(SEALED) && FallingBlock.isFree(level.getBlockState(pos.below())))
                net.minecraft.world.entity.item.FallingBlockEntity.fall(level,pos,state);
        }
        @Override public void onLand(Level level,BlockPos pos,BlockState state,BlockState replaced,net.minecraft.world.entity.item.FallingBlockEntity entity) {
            level.setBlock(pos,state.setValue(FALLS,false),3);
            level.playSound(null,pos,SoundEvents.STONE_BREAK,SoundSource.BLOCKS,0.7F,0.8F);
        }
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity owner,net.minecraft.world.item.ItemStack item) {
            if (level.isClientSide || !state.is(OasisBlocks.get("limestone_brick_small"))) return;
            for (var p:BlockPos.betweenClosed(pos.offset(-1,0,-1),pos.offset(1,1,1))) {
                if (level.getBlockState(p).getBlock() instanceof KilnBlock) KilnBlock.tryMakeMultiblock(level,p.immutable());
            }
        }
        @Override public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return state.getValue(SEALED) ? 0 : super.getDestroyProgress(state, player, level, pos);
        }
        @Override public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
            return state.getValue(SEALED) ? 3600000 : super.getExplosionResistance(state, level, pos, explosion);
        }
        @Override public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.entity.Entity mob) {
            return !state.getValue(SEALED) && super.canEntityDestroy(state, level, pos, mob);
        }
        @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
            return state.getValue(SEALED) ? net.minecraft.world.level.material.PushReaction.BLOCK : null;
        }
    }

    static final class Face extends CarvedPumpkinBlock {
        Face(Properties properties) { super(properties); }

        private static java.util.List<BlockPos> pattern(LevelReader level, BlockPos head) {
            Block body = OasisBlocks.get("khnumite_block");
            if (!level.getBlockState(head.below()).is(body) || !level.getBlockState(head.below(2)).is(body)) return java.util.List.of();
            for (Direction axis : new Direction[]{Direction.EAST, Direction.SOUTH}) {
                var left = head.relative(axis);
                var right = head.relative(axis.getOpposite());
                if (level.isEmptyBlock(left) && level.isEmptyBlock(right)
                        && level.isEmptyBlock(left.below(2)) && level.isEmptyBlock(right.below(2))
                        && level.getBlockState(left.below()).is(body) && level.getBlockState(right.below()).is(body)) {
                    return java.util.List.of(head, head.below(), head.below(2), left.below(), right.below());
                }
            }
            return java.util.List.of(head, head.below(), head.below(2));
        }

        @Override public boolean canSpawnGolem(LevelReader level, BlockPos pos) {
            return !pattern(level, pos).isEmpty();
        }

        @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
            if (!(level instanceof ServerLevel server) || previous.is(this) || moved) return;
            var parts = pattern(server, pos);
            if (parts.isEmpty()) return;
            if (!(parts.size() == 5 ? DesertConfig.ALLY_WARDEN : DesertConfig.ALLY_GUARD).enabled().get()) return;
            var mob = (parts.size() == 5 ? TempleMobs.ALLY_WARDEN : TempleMobs.ALLY_GUARD).get().create(server);
            if (mob == null) return;
            mob.moveTo(pos.getX()+0.5, pos.getY()-1.95, pos.getZ()+0.5, state.getValue(FACING).toYRot(), 0);
            var saved = parts.stream().map(server::getBlockState).toList();
            for (var p : parts) server.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            if (!server.addFreshEntity(mob)) {
                for (int i = 0; i < parts.size(); i++) server.setBlock(parts.get(i), saved.get(i), 3);
                return;
            }
            for (int i = 0; i < parts.size(); i++) {
                server.levelEvent(2001, parts.get(i), Block.getId(saved.get(i)));
                server.blockUpdated(parts.get(i), Blocks.AIR);
            }
            for (var player : server.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, mob.getBoundingBox().inflate(5))) {
                net.minecraft.advancements.CriteriaTriggers.SUMMONED_ENTITY.trigger(player, mob);
            }
        }
    }
}
