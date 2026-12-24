package com.hp.sandbound;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraftforge.eventbus.api.IEventBus;

final class PalmWork {
    static final Map<String, WoodType> WOODS = Map.of(
            "palm", WoodType.register(new WoodType("atum:palm", BlockSetType.OAK)),
            "deadwood", WoodType.register(new WoodType("atum:deadwood", BlockSetType.OAK)));


    static Block sign(String id, boolean wall) {
        String wood = id.substring(0, id.indexOf('_'));
        var type = WOODS.get(wood);
        if (!wall) return new StandingSignBlock(Properties.copy(Blocks.OAK_SIGN),type);
        return new WallSignBlock(Properties.copy(Blocks.OAK_WALL_SIGN).lootFrom(() -> OasisBlocks.get(wood + "_sign")),type);
    }

    static final class Scaffold extends ScaffoldingBlock {
        Scaffold() {
            super(Properties.copy(Blocks.SCAFFOLDING));
        }

        static int support(BlockGetter level, BlockPos pos) {
            var below = level.getBlockState(pos.below());
            int distance = 7;
            if (below.getBlock() instanceof ScaffoldingBlock) distance = below.getValue(DISTANCE);
            else if (below.isFaceSturdy(level, pos.below(), Direction.UP)) return 0;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                var side = level.getBlockState(pos.relative(direction));
                if (side.getBlock() instanceof ScaffoldingBlock) distance = Math.min(distance, side.getValue(DISTANCE) + 1);
            }
            return distance;
        }

        private BlockState supported(BlockState state, BlockGetter level, BlockPos pos) {
            int distance = support(level, pos);
            return state.setValue(DISTANCE, distance).setValue(BOTTOM,
                    distance > 0 && !(level.getBlockState(pos.below()).getBlock() instanceof ScaffoldingBlock));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return supported(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return support(level, pos) < 7;
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            var next = supported(state, level, pos);
            if (next.getValue(DISTANCE) < 7) {
                if (state != next) level.setBlockAndUpdate(pos, next);
            } else if (state.getValue(DISTANCE) == 7) FallingBlockEntity.fall(level, pos, next);
            else level.destroyBlock(pos, true);
        }
    }

    static final class ScaffoldItem extends ScaffoldingBlockItem {
        ScaffoldItem(Block block) {
            super(block, new Item.Properties());
        }

        @Override
        public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            if (level.getBlockState(pos).is(getBlock())) return super.updatePlacementContext(context);
            return Scaffold.support(level, pos) < 7 ? context : null;
        }
    }

    static final class Branch extends PipeBlock implements SimpleWaterloggedBlock {
        Branch(Properties properties) {
            super(0.125F, properties);
            BlockState state = defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH).setValue(BlockStateProperties.WATERLOGGED, false);
            for (var property : PROPERTY_BY_DIRECTION.values()) state = state.setValue(property, false);
            registerDefaultState(state);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
        }

        private boolean connected(BlockState state, Direction side) {
            return state.is(this) && state.getValue(BlockStateProperties.FACING) == side.getOpposite();
        }

        @Override
        public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return super.getShape(state.setValue(PROPERTY_BY_DIRECTION.get(state.getValue(BlockStateProperties.FACING)), true), level, pos, context);
        }

        private BlockState transform(BlockState state, java.util.function.UnaryOperator<Direction> turn) {
            var result = state.setValue(BlockStateProperties.FACING, turn.apply(state.getValue(BlockStateProperties.FACING)));
            for (var side : Direction.values())
                result = result.setValue(PROPERTY_BY_DIRECTION.get(turn.apply(side)), state.getValue(PROPERTY_BY_DIRECTION.get(side)));
            return result;
        }

        @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
            return transform(state, rotation::rotate);
        }
        @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
            return transform(state, mirror::mirror);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            var pos = context.getClickedPos();
            var level = context.getLevel();
            var state = defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite())
                    .setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
            for (var side : Direction.values()) {
                state = state.setValue(PROPERTY_BY_DIRECTION.get(side), connected(level.getBlockState(pos.relative(side)), side));
            }
            return state;
        }

        @Override
        public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
            if (state.getValue(BlockStateProperties.WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return state.setValue(PROPERTY_BY_DIRECTION.get(side), connected(neighbor, side));
        }

        @Override
        public FluidState getFluidState(BlockState state) {
            return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }
    }
}
