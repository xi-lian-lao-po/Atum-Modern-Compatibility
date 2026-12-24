package com.hp.sandbound;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.registries.DeferredRegister;

final class DisplayCase extends BaseEntityBlock implements SimpleWaterloggedBlock {
    static final List<String> NAMES = List.of("acacia", "alabaster", "deadwood", "limestone", "nebu", "palm", "porphyry")
            .stream().map(wood -> wood + "_curio_display").toList();
    static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "atum");
    static final Supplier<BlockEntityType<Stand>> TYPE = TYPES.register("curio_display", () ->
            BlockEntityType.Builder.of(Stand::new, NAMES.stream().map(OasisBlocks::get).toArray(Block[]::new)).build(null));
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final BooleanProperty WATER = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 16, 13);

    DisplayCase(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WATER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATER, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATER) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        if (state.getValue(WATER)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Stand(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
                ItemStack held = player.getItemInHand(hand);
        if (!(level.getBlockEntity(pos) instanceof Stand stand) || player.isSpectator()) return InteractionResult.PASS;
        if (held.isEmpty() == stand.item.isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            if (held.isEmpty()) {
                player.setItemInHand(hand, stand.item);
                stand.item = ItemStack.EMPTY;
            } else {
                stand.item = held.copyWithCount(1);
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
            stand.setChanged();
            level.sendBlockUpdated(pos, state, state, UPDATE_CLIENTS);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && !level.isClientSide() && level.getBlockEntity(pos) instanceof Stand stand) {
            popResource(level, pos, stand.item);
            stand.item = ItemStack.EMPTY;
        }
        super.onRemove(state, level, pos, next, moving);
    }

    static final class Stand extends BlockEntity {
        ItemStack item = ItemStack.EMPTY;

        Stand(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            item = ItemStack.of(tag.getCompound("DisplayItem"));
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.put("DisplayItem", item.save(new CompoundTag()));
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
