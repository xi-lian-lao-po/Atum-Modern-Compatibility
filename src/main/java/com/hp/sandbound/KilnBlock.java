package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class KilnBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty MULTIBLOCK_PRIMARY = BooleanProperty.create("multiblock_primary");
    public static final BooleanProperty MULTIBLOCK_SECONDARY = BooleanProperty.create("multiblock_secondary");

    private static final ThreadLocal<Boolean> INTERNAL_CHANGE = ThreadLocal.withInitial(() -> false);

    public KilnBlock(BlockBehaviour.Properties properties) {
        super(properties.sound(SoundType.STONE).lightLevel(state -> state.getValue(LIT) ? 13 : 0));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(MULTIBLOCK_PRIMARY, false)
                .setValue(MULTIBLOCK_SECONDARY, false));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KilnBlockEntity(HeatWorks.KILN.get(), pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, HeatWorks.KILN.get(), KilnBlockEntity::serverTick);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        tryMakeMultiblock(level, pos);
        tryMakeMultiblock(level, pos.relative(state.getValue(FACING).getCounterClockWise()));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return openKiln(level, pos, player);
    }

    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!oldState.is(newState.getBlock()) && !isInternalChange()) {
            destroyMultiblock(level, pos, oldState);
        }
        super.onRemove(oldState, level, pos, newState, isMoving);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, MULTIBLOCK_PRIMARY, MULTIBLOCK_SECONDARY);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public static InteractionResult openKiln(Level level, BlockPos pos, Player player) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof KilnBlock && !state.getValue(MULTIBLOCK_PRIMARY) && !state.getValue(MULTIBLOCK_SECONDARY)) {
            tryMakeMultiblock(level, pos);
            tryMakeMultiblock(level, pos.relative(state.getValue(FACING).getCounterClockWise()));
        }
        BlockPos primaryPos = getPrimaryPosition(level, pos);
        if (!(level.getBlockEntity(primaryPos) instanceof KilnBlockEntity kiln) || !kiln.isPrimary()) return InteractionResult.PASS;
        if (level.getBlockEntity(primaryPos) instanceof MenuProvider provider
                && player instanceof ServerPlayer serverPlayer) {
            net.minecraftforge.network.NetworkHooks.openScreen(serverPlayer, provider, primaryPos);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public static BlockPos getPrimaryPosition(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof KilnBlock
                && state.getValue(MULTIBLOCK_SECONDARY)) {
            return pos.relative(state.getValue(FACING).getCounterClockWise());
        }
        if (level.getBlockEntity(pos) instanceof KilnBlockEntity kiln
                && kiln.getPrimaryPos() != null) {
            return kiln.getPrimaryPos();
        }
        return pos;
    }

    @Nullable
    public static BlockPos getSecondaryKilnFromPrimary(Level level, BlockPos primaryPos) {
        BlockState state = level.getBlockState(primaryPos);
        if (!(state.getBlock() instanceof KilnBlock)) {
            return null;
        }
        BlockPos secondaryPos = primaryPos.relative(state.getValue(FACING).getClockWise());
        BlockState secondaryState = level.getBlockState(secondaryPos);
        if (secondaryState.getBlock() == state.getBlock()
                && secondaryState.getValue(FACING) == state.getValue(FACING)) {
            return secondaryPos;
        }
        return null;
    }

    public static void updateLitState(Level level, BlockPos primaryPos, boolean lit) {
        BlockState primaryState = level.getBlockState(primaryPos);
        if (primaryState.getBlock() instanceof KilnBlock) {
            level.setBlock(primaryPos, primaryState.setValue(LIT, lit), 3);
            BlockPos secondaryPos = getSecondaryKilnFromPrimary(level, primaryPos);
            if (secondaryPos != null) {
                BlockState secondaryState = level.getBlockState(secondaryPos);
                level.setBlock(secondaryPos, secondaryState.setValue(LIT, lit), 3);
            }
        }
    }

    public static void tryMakeMultiblock(Level level, BlockPos primaryPos) {
        BlockState primaryState = level.getBlockState(primaryPos);
        if (!(primaryState.getBlock() instanceof KilnBlock)
                || primaryState.getValue(MULTIBLOCK_PRIMARY)
                || primaryState.getValue(MULTIBLOCK_SECONDARY)) {
            return;
        }
        Direction facing = primaryState.getValue(FACING);
        BlockPos secondaryPos = primaryPos.relative(facing.getClockWise());
        BlockState secondaryState = level.getBlockState(secondaryPos);
        if (!(secondaryState.getBlock() instanceof KilnBlock)
                || secondaryState.getValue(FACING) != facing
                || secondaryState.getValue(MULTIBLOCK_PRIMARY)
                || secondaryState.getValue(MULTIBLOCK_SECONDARY)) {
            return;
        }

        List<BlockPos> framePositions = getFramePositions(primaryPos, secondaryPos, facing);
        for (BlockPos framePos : framePositions) {
            if (!level.getBlockState(framePos).is(OasisBlocks.get("limestone_brick_small")) || level.getBlockState(framePos).getValue(TempleLocks.SEALED)) {
                return;
            }
        }

        runInternalChange(() -> {
            level.setBlock(primaryPos, primaryState.setValue(MULTIBLOCK_PRIMARY, true), 3);
            level.setBlock(secondaryPos, secondaryState.setValue(MULTIBLOCK_SECONDARY, true), 3);
            for (BlockPos framePos : framePositions) {
                boolean upperFrame = framePos.getY() == primaryPos.getY();
                level.setBlock(framePos, OasisBlocks.get("kiln_fake").defaultBlockState()
                        .setValue(KilnFakeBlock.UP, upperFrame), 3);
            }
            setPrimaryForStructure(level, primaryPos, secondaryPos, framePositions);
        });
    }

    private static List<BlockPos> getFramePositions(BlockPos primaryPos, BlockPos secondaryPos, Direction facing) {
        Direction back = facing.getOpposite();
        List<BlockPos> positions = new ArrayList<>(6);
        addFramePositions(positions, primaryPos, back);
        addFramePositions(positions, secondaryPos, back);
        return positions;
    }

    private static void addFramePositions(List<BlockPos> positions, BlockPos kilnPos, Direction back) {
        positions.add(kilnPos.below());
        positions.add(kilnPos.relative(back));
        positions.add(kilnPos.relative(back).below());
    }

    private static void setPrimaryForStructure(Level level, BlockPos primaryPos, BlockPos secondaryPos,
                                               List<BlockPos> framePositions) {
        List<BlockPos> allPositions = new ArrayList<>(framePositions);
        allPositions.add(primaryPos);
        allPositions.add(secondaryPos);
        for (BlockPos position : allPositions) {
            if (level.getBlockEntity(position) instanceof KilnBlockEntity kiln) {
                kiln.setPrimaryPos(primaryPos);
            }
        }
    }

    public static void destroyMultiblock(Level level, BlockPos sourcePos, @Nullable BlockState sourceState) {
        if (level.isClientSide()) return;
        BlockState state = sourceState == null ? level.getBlockState(sourcePos) : sourceState;
        if (state.getBlock() instanceof KilnBlock && !state.getValue(MULTIBLOCK_PRIMARY) && !state.getValue(MULTIBLOCK_SECONDARY)) return;
        if (state.getBlock() instanceof KilnFakeBlock && (!(level.getBlockEntity(sourcePos) instanceof KilnBlockEntity frame)
                || frame.getPrimaryPos() == null)) return;
        BlockPos primaryPos = sourcePos;
        if (state.getBlock() instanceof KilnBlock && state.getValue(MULTIBLOCK_SECONDARY)) {
            primaryPos = sourcePos.relative(state.getValue(FACING).getCounterClockWise());
        } else if (!(state.getBlock() instanceof KilnBlock)
                && level.getBlockEntity(sourcePos) instanceof KilnBlockEntity kiln
                && kiln.getPrimaryPos() != null) {
            primaryPos = kiln.getPrimaryPos();
        }

        BlockState primaryState = level.getBlockState(primaryPos);
        Direction facing = primaryState.getBlock() instanceof KilnBlock
                ? primaryState.getValue(FACING)
                : state.getBlock() instanceof KilnBlock ? state.getValue(FACING) : Direction.NORTH;
        BlockPos secondaryPos = primaryPos.relative(facing.getClockWise());
        List<BlockPos> framePositions = getFramePositions(primaryPos, secondaryPos, facing);

        if (level.getBlockEntity(primaryPos) instanceof KilnBlockEntity primary
                && level instanceof net.minecraft.server.level.ServerLevel) {
            Containers.dropContents(level, primaryPos, primary);
        }

        BlockPos finalPrimaryPos = primaryPos;
        runInternalChange(() -> {
            for (BlockPos kilnPos : List.of(finalPrimaryPos, secondaryPos)) {
                BlockState kilnState = level.getBlockState(kilnPos);
                if (kilnState.getBlock() instanceof KilnBlock && (kilnState.getValue(MULTIBLOCK_PRIMARY) || kilnState.getValue(MULTIBLOCK_SECONDARY))) {
                    level.setBlock(kilnPos, kilnState.setValue(LIT, false)
                            .setValue(MULTIBLOCK_PRIMARY, false)
                            .setValue(MULTIBLOCK_SECONDARY, false), 3);
                }
                if (level.getBlockEntity(kilnPos) instanceof KilnBlockEntity kiln) {
                    kiln.setPrimaryPos(null);
                }
            }
            for (BlockPos framePos : framePositions) {
                if (level.getBlockState(framePos).getBlock() == OasisBlocks.get("kiln_fake")) {
                    level.setBlock(framePos, OasisBlocks.get("limestone_brick_small").defaultBlockState(), 3);
                }
            }
        });
    }

    public static void destroyMultiblock(Level level, BlockPos sourcePos) {
        destroyMultiblock(level, sourcePos, null);
    }

    public static boolean isInternalChange() {
        return INTERNAL_CHANGE.get();
    }

    private static void runInternalChange(Runnable action) {
        boolean previous = INTERNAL_CHANGE.get();
        INTERNAL_CHANGE.set(true);
        try {
            action.run();
        } finally {
            INTERNAL_CHANGE.set(previous);
        }
    }
}
