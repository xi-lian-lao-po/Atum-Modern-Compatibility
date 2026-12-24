package com.hp.sandbound;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class HandMill extends Block implements EntityBlock, SimpleWaterloggedBlock {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty WATER = BlockStateProperties.WATERLOGGED;
    static final BooleanProperty WHEEL = BooleanProperty.create("wheel");
    static final IntegerProperty SPOOL = IntegerProperty.create("spool", 0, 3);
    private static final VoxelShape MILL = box(1.92, 0, 1.92, 14.08, 6.08, 14.08);
    private static final VoxelShape LOOM = box(1, 0, 1, 15, 16, 15);
    private final boolean wheel;

    HandMill(boolean wheel) {
        super(Properties.copy(wheel ? Blocks.OAK_PLANKS : Blocks.STONE_BRICKS).noOcclusion());
        this.wheel = wheel;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WATER, false)
                .setValue(WHEEL, false).setValue(SPOOL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATER, WHEEL, SPOOL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATER, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATER) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos adjacent) {
        if (state.getValue(WATER)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, other, level, pos, adjacent);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return wheel ? LOOM : MILL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InventoryBlock(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
                ItemStack held = player.getItemInHand(hand);
        Direction side = hit.getDirection();
        if (wheel && side != Direction.UP && side != state.getValue(FACING)) return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof InventoryBlock mill) {
            if (wheel && side == state.getValue(FACING)) mill.take(player, 1);
            else mill.turn(player, held);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!old.is(next.getBlock()) && level.getBlockEntity(pos) instanceof InventoryBlock inventory) Containers.dropContents(level, pos, inventory);
        super.onRemove(old, level, pos, next, moving);
    }

    static final class InventoryBlock extends SidedStorage implements WorldlyContainer {
        private final boolean wheel;
        private NonNullList<ItemStack> slots = NonNullList.withSize(2, ItemStack.EMPTY);
        private int turns;

        float angle() {
            return turns % 15 * 24.0F;
        }

        @Override
        public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag() {
            var tag = new CompoundTag();
            tag.putInt("Turns", turns);
            return tag;
        }

        InventoryBlock(BlockPos pos, BlockState state) {
            super(((HandMill) state.getBlock()).wheel ? Workshop.WHEEL.get() : Workshop.MILL.get(), pos, state);
            wheel = ((HandMill) state.getBlock()).wheel;
        }

        private MillRecipe lookup(ItemStack stack) {
            if (level == null || stack.isEmpty()) return null;
            var type = Workshop.SERIALIZERS.get(wheel ? "spinning_wheel" : "quern").type;
            var match = level.getRecipeManager().getRecipeFor(type, new net.minecraft.world.SimpleContainer(stack), level);
            return match.isEmpty() ? null : match.get();
        }

        void turn(Player player, ItemStack held) {
            var input = slots.get(0);
            if (!slots.get(1).isEmpty()) return;
            if (player.isShiftKeyDown() && held.isEmpty()) {
                take(player, 0);
                return;
            }
            if (!held.isEmpty() && canPlaceItem(0, held)) {
                if (input.isEmpty()) slots.set(0, held.copyWithCount(1));
                else input.grow(1);
                if (!player.getAbilities().instabuild) held.shrink(1);
                sync();
                return;
            }
            MillRecipe recipe = lookup(input);
            if (recipe == null) return;
            int step = recipe.rotations * (wheel ? 1 : 15);
            int required = recipe.units * step;
            // 未完成的材料仍在输入槽，拆除或重载时不会丢失半成品。
            if (turns < step * Math.min(input.getCount(), recipe.units)) turns++;
            if (turns >= required && input.getCount() >= recipe.units) {
                var result = recipe.assemble(new net.minecraft.world.SimpleContainer(input), level.registryAccess());
                if (result.isEmpty() || result.getCount() > result.getMaxStackSize()) return;
                input.shrink(recipe.units);
                turns = 0;
                if (wheel) slots.set(1, result);
                else Block.popResource(level, worldPosition.above(), result);
            }
            sync();
        }

        private void sync() {
            setChanged();
            if (level == null || level.isClientSide() || isRemoved()) return;
            BlockState old = getBlockState();
            int spool = 0;
            if (wheel) {
                MillRecipe recipe = lookup(slots.get(0));
                if (!slots.get(1).isEmpty()) spool = 3;
                else if (recipe != null) spool = Math.min(2, 3 * (turns / recipe.rotations) / recipe.units);
            }
            BlockState next = old.setValue(SPOOL, spool).setValue(WHEEL, wheel && turns > 0);
            if (next != old) level.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
            else if (!wheel) level.sendBlockUpdated(worldPosition, old, old, Block.UPDATE_CLIENTS);
        }

        void take(Player player, int slot) {
            var result = removeItem(slot, Integer.MAX_VALUE);
            if (!result.isEmpty()) player.getInventory().placeItemBackInInventory(result);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack result = super.removeItem(slot, amount);
            if (!result.isEmpty()) {
                if (slot == 0) turns = 0;
                sync();
            }
            return result;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (slot != 0 || !slots.get(1).isEmpty()) return false;
            var input = slots.get(0);
            if (!input.isEmpty() && !ItemStack.isSameItemSameTags(input, stack)) return false;
            var recipe = lookup(stack);
            return recipe != null && input.getCount() < Math.min(stack.getMaxStackSize(), wheel ? recipe.units : 64);
        }

        @Override public int[] getSlotsForFace(Direction face) {
            if (face == Direction.DOWN) return wheel ? new int[]{1} : new int[0];
            return wheel && face == Direction.UP ? new int[0] : new int[]{0};
        }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) { return canPlaceItem(slot, stack); }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) { return slot == 1 && wheel; }
        @Override public int getContainerSize() { return slots.size(); }
        @Override protected NonNullList<ItemStack> getItems() { return slots; }
        @Override protected void setItems(NonNullList<ItemStack> stacks) { slots = stacks; }
        @Override protected Component getDefaultName() { return Component.translatable(getBlockState().getBlock().getDescriptionId()); }
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return null; }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            slots = NonNullList.withSize(2, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, slots);
            turns = Math.max(0, tag.getInt("Turns"));
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            ContainerHelper.saveAllItems(tag, slots);
            tag.putInt("Turns", turns);
        }
    }
}
