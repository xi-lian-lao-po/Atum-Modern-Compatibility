package com.hp.sandbound;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

final class Sarcophagus extends ChestBlock {
    static final Supplier<BlockEntityType<Tomb>> TOMB = DesertStorage.TYPES.register("sarcophagus",
            () -> BlockEntityType.Builder.of(Tomb::new, OasisBlocks.get("sarcophagus")).build(null));
    static final BooleanProperty LOCKED = BooleanProperty.create("locked");

    Sarcophagus() {
        super(Properties.copy(Blocks.CHEST).strength(4, 1200).requiresCorrectToolForDrops().sound(SoundType.STONE), TOMB::get);
        registerDefaultState(defaultBlockState().setValue(LOCKED, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOCKED);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Tomb(pos, state); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        var pos = ctx.getClickedPos().relative(facing.getClockWise());
        var level = ctx.getLevel();
        if (!level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced(ctx)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(TYPE, ChestType.LEFT).setValue(LOCKED, false)
                .setValue(WATERLOGGED, level.getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity owner, ItemStack stack) {
        super.setPlacedBy(level, pos, state, owner, stack);
        if (!level.isClientSide) {
            BlockPos other = pos.relative(getConnectedDirection(state));
            level.setBlock(other, state.setValue(TYPE, ChestType.RIGHT).setValue(WATERLOGGED, level.getFluidState(other).is(Fluids.WATER)), 3);
        }
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos next) {
        if (!state.getValue(LOCKED) && state.getValue(TYPE) != ChestType.SINGLE && side == getConnectedDirection(state)
                && (!other.is(this) || other.getValue(TYPE) == state.getValue(TYPE))) return Blocks.AIR.defaultBlockState();
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state;
    }

    @Override public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(LOCKED) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LOCKED) ? null : super.getMenuProvider(state, level, pos);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(LOCKED)) return super.use(state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server) {
            BlockPos left = state.getValue(TYPE) == ChestType.RIGHT ? pos.relative(getConnectedDirection(state)) : pos;
            if (level.getBlockEntity(left) instanceof Tomb tomb && !tomb.awaken(server, player)) {
                player.displayClientMessage(Component.translatable("chat.atum.cannot_spawn_pharaoh"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    static final class Tomb extends ChestBlockEntity {
        private UUID ruler;
        Tomb(BlockPos pos, BlockState state) { super(TOMB.get(), pos, state); }
        @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }

        @Override public boolean canPlaceItem(int slot, ItemStack stack) {
            return !getBlockState().getValue(LOCKED) && super.canPlaceItem(slot,stack);
        }

        @Override public boolean canTakeItem(net.minecraft.world.Container target, int slot, ItemStack stack) {
            return !getBlockState().getValue(LOCKED) && super.canTakeItem(target,slot,stack);
        }

        private boolean awaken(ServerLevel level, Player player) {
            if (level.getDifficulty() == Difficulty.PEACEFUL || ruler != null || !DesertConfig.PHARAOH.enabled().get()) return false;
            Direction front = getBlockState().getValue(FACING);
            Direction right = front.getClockWise();
            if (!(level.getBlockEntity(worldPosition.relative(right)) instanceof Tomb partner)
                    || partner.ruler != null || !partner.getBlockState().getValue(LOCKED)) return false;
            String god = null;
            for (int side : new int[]{-2, 3}) for (int depth : new int[]{-1, 2}) {
                String torch = TempleLocks.flame(level, worldPosition.relative(right, side).relative(front, depth));
                if (torch == null || god != null && !god.equals(torch)) return false;
                god = torch;
            }
            var boss = TempleMobs.PHARAOH.get().create(level);
            if (boss == null) return false;
            boss.bind(worldPosition, god);
            boss.moveTo(worldPosition.getX()+0.5+right.getStepX()*0.5+front.getStepX(), worldPosition.getY(),
                    worldPosition.getZ()+0.5+right.getStepZ()*0.5+front.getStepZ(), front.toYRot(), 0);
            boss.setTarget(player);
            if (!level.noCollision(boss) || !level.addFreshEntity(boss)) return false;
            boss.playSound(DesertMobs.AWAKEN.get(), 1.0F, 1.0F);
            var text=boss.getDisplayName().copy().append(Component.translatable("chat.atum.pharaoh_worshiper"))
                    .append(God.valueOf(boss.god().toUpperCase(java.util.Locale.ROOT)).getDisplayName())
                    .append(Component.translatable("chat.atum.pharaoh_awakened")).append(player.getDisplayName());
            for (var viewer:level.players()) if (viewer.distanceToSqr(boss)<=4096) viewer.sendSystemMessage(text);
            ruler = partner.ruler = boss.getUUID();
            setChanged();
            partner.setChanged();
            return true;
        }

        void release(ServerLevel server, UUID defeated, boolean reward) {
            if (!defeated.equals(ruler)) return;
            if (reward && server.dimension()==BasinPortal.ATUM)
                PyramidRelease.get(server).enqueue(worldPosition,getBlockState().getValue(FACING));
            BlockPos other = worldPosition.relative(getConnectedDirection(getBlockState()));
            for (var pos : new BlockPos[]{worldPosition, other}) {
                if (!(server.getBlockEntity(pos) instanceof Tomb half) || !defeated.equals(half.ruler)) continue;
                half.ruler = null;
                if (reward) {
                    half.setLootTable(OasisBlocks.key("chests/pharaoh"), server.getRandom().nextLong());
                    server.setBlockAndUpdate(pos, half.getBlockState().setValue(LOCKED, false));
                }
                half.setChanged();
            }
        }

        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            if (ruler != null) tag.putUUID("Ruler", ruler);
        }
        @Override public void load(CompoundTag tag) {
            super.load(tag);
            ruler = tag.hasUUID("Ruler") ? tag.getUUID("Ruler") : null;
        }
    }
}
