package com.hp.sandbound;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.*;

final class DesertGround {
    static boolean flatten(UseOnContext context, ToolAction action) {
        return action == ToolActions.SHOVEL_FLATTEN && context.getClickedFace() != Direction.DOWN
                && context.getLevel().getBlockState(context.getClickedPos().above()).isAir();
    }

    static final class Tile extends net.minecraft.world.level.block.CarpetBlock implements net.minecraft.world.level.block.SimpleWaterloggedBlock {
        Tile(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(BlockStateProperties.WATERLOGGED);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,ctx.getLevel().getFluidState(ctx.getClickedPos()).is(net.minecraft.world.level.material.Fluids.WATER));
        }
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockState state) {
            return state.getValue(BlockStateProperties.WATERLOGGED)?net.minecraft.world.level.material.Fluids.WATER.getSource(false):super.getFluidState(state);
        }
        @Override public BlockState updateShape(BlockState state,Direction side,BlockState neighbor,net.minecraft.world.level.LevelAccessor level,BlockPos pos,BlockPos other) {
            var water=net.minecraft.world.level.material.Fluids.WATER;
            if (state.getValue(BlockStateProperties.WATERLOGGED)) level.scheduleTick(pos,water,water.getTickDelay(level));
            return super.updateShape(state,side,neighbor,level,pos,other);
        }
    }

    static final class Sand extends SandBlock {
        Sand() {
            super(0xe1be83, Properties.copy(Blocks.SAND));
        }

        @Override
        public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
            return flatten(context, action) ? OasisBlocks.get("strange_sand_path").defaultBlockState()
                    : super.getToolModifiedState(state, context, action, simulate);
        }
    }

    static final class Path extends DirtPathBlock {
        private final String ground;
        Path(String ground) {
            super(Properties.copy(Blocks.DIRT_PATH).lootFrom(() -> OasisBlocks.get(ground)));
            this.ground = ground;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos())
                    ? defaultBlockState() : OasisBlocks.get(ground).defaultBlockState();
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, pushEntitiesUp(state, OasisBlocks.get(ground).defaultBlockState(), level, pos));
            }
        }
    }

    static final class Layer extends SandBlock {
        private static final VoxelShape[] SHAPES = new VoxelShape[8];
        static {
            for (int i = 0; i < SHAPES.length; i++) SHAPES[i] = box(0, 0, 0, 16, 2 * (i + 1), 16);
        }

        Layer() {
            super(0xe1be83, Properties.copy(Blocks.SAND).noOcclusion().noLootTable());
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LAYERS, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.LAYERS);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPES[state.getValue(BlockStateProperties.LAYERS) - 1];
        }

        @Override
        public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
            return context.getItemInHand().is(asItem()) && state.getValue(BlockStateProperties.LAYERS) < 8
                    && (!context.replacingClickedOnBlock() || context.getClickedFace() == Direction.UP);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            var old = context.getLevel().getBlockState(context.getClickedPos());
            if (!old.is(this)) return defaultBlockState();
            int layers = old.getValue(BlockStateProperties.LAYERS);
            if (layers >= 7) return OasisBlocks.get("sand").defaultBlockState();
            return old.setValue(BlockStateProperties.LAYERS, layers + 1);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
            return List.of(new ItemStack(this, state.getValue(BlockStateProperties.LAYERS)));
        }
    }
}
