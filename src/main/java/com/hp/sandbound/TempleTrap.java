package com.hp.sandbound;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.DeferredRegister;

final class TempleTrap extends BaseEntityBlock {
    static final List<String> NAMES = List.of("arrow_trap", "burning_trap", "poison_trap", "smoke_trap", "tar_trap");
    static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "atum");
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "atum");
    static final Supplier<MenuType<TrapMenu>> MENU = MENUS.register("trap", () -> new MenuType<>(TrapMenu::new, FeatureFlags.DEFAULT_FLAGS));
    static final Supplier<BlockEntityType<Engine>> TYPE = TYPES.register("trap", () ->
            BlockEntityType.Builder.of(Engine::new, NAMES.stream().map(OasisBlocks::get).toArray(Block[]::new)).build(null));
    static final DirectionProperty FACING = BlockStateProperties.FACING;
    static final BooleanProperty DISABLED = BooleanProperty.create("disabled");
    private final String name;

    TempleTrap(String name, Properties props) {
        super(props);
        this.name = name;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(DISABLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DISABLED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite())
                .setValue(DISABLED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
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
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Engine(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, TYPE.get(), Engine::run);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moving) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof Engine engine) || engine.temple) return;
        if (level.hasNeighborSignal(pos)) {
            if (!state.getValue(DISABLED)) level.setBlockAndUpdate(pos, state.setValue(DISABLED, true));
        } else if (state.getValue(DISABLED)) level.scheduleTick(pos, this, 4);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.hasNeighborSignal(pos) && level.getBlockEntity(pos) instanceof Engine engine && !engine.temple) {
            level.setBlockAndUpdate(pos, state.setValue(DISABLED, false));
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof Engine engine)) return InteractionResult.PASS;
        if (engine.temple) {
            if (state.getValue(DISABLED) || !(player.getMainHandItem().isCorrectToolForDrops(state)
                    || player.getOffhandItem().isCorrectToolForDrops(state))) return InteractionResult.PASS;
            level.setBlockAndUpdate(pos, state.setValue(DISABLED, true));
            level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 1, 1);
        } else player.openMenu(engine);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && level.getBlockEntity(pos) instanceof Engine engine) Containers.dropContents(level, pos, engine);
        super.onRemove(state, level, pos, next, moving);
    }

    static final class Engine extends net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity {
        private NonNullList<ItemStack> fuel = NonNullList.withSize(1, ItemStack.EMPTY);
        private int burn, duration, cooldown = 80;
        private boolean temple;
        boolean fromTemple() { return temple; }

        Engine(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
        }

        @Override
        public int getContainerSize() { return 1; }

        @Override
        protected NonNullList<ItemStack> getItems() { return fuel; }

        @Override
        protected void setItems(NonNullList<ItemStack> items) { fuel = items; }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return !temple && net.minecraftforge.common.ForgeHooks.getBurnTime(stack, null) >= 10;
        }

        @Override
        protected Component getDefaultName() { return getBlockState().getBlock().getName(); }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return new TrapMenu(id, inventory, this, new DataSlot() {
                public int get() { return duration == 0 ? 0 : burn * 13 / duration; }
                public void set(int value) {}
            });
        }

        private boolean power() {
            if (temple) return true;
            if (burn > 0) return true;
            ItemStack input = fuel.get(0);
            int time = net.minecraftforge.common.ForgeHooks.getBurnTime(input, null) / 10;
            if (time <= 0) return false;
            duration = burn = time;
            ItemStack container = input.getCraftingRemainingItem();
            input.shrink(1);
            if (input.isEmpty()) setItem(0, container);
            else if (!container.isEmpty()) Block.popResource(level, worldPosition, container);
            setChanged();
            return true;
        }

        private static void run(Level level, BlockPos pos, BlockState state, Engine engine) {
            if (state.getValue(DISABLED) || !engine.power()) return;
            String name = ((TempleTrap) state.getBlock()).name;
            boolean ranged = name.equals("arrow_trap");
            if (ranged && engine.cooldown > 0) engine.cooldown--;
            if (!ranged || engine.cooldown == 0) engine.trigger(level, pos, state.getValue(FACING), name, ranged);
            if (!engine.temple && --engine.burn == 0) engine.setChanged();
        }

        private void trigger(Level level, BlockPos pos, Direction facing, String name, boolean ranged) {
            var axis = Vec3.atLowerCornerOf(facing.getNormal());
            var origin = Vec3.atCenterOf(pos).add(axis.scale(0.55));
            var bounds = new AABB(pos.relative(facing)).expandTowards(axis.scale(ranged ? 12 : 0)).inflate(ranged ? 1 : 0.05);
            for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds)) {
                if (!target.isAlive() || target.isSpectator() || target instanceof Player player && player.isCreative()
                        || temple && !(target instanceof Player)) continue;
                if (ranged) {
                    var end = target.getBoundingBox().getCenter();
                    if (level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target))
                            .getType() != HitResult.Type.MISS) continue;
                    var arrow = new Arrow(level, origin.x, origin.y, origin.z);
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                    var delta = end.subtract(origin);
                    arrow.shoot(delta.x, delta.y + delta.horizontalDistance() * 0.2, delta.z, 1.2F, 1);
                    level.addFreshEntity(arrow);
                    level.playSound(null, pos, SoundEvents.ARROW_SHOOT, SoundSource.BLOCKS, 1, 1);
                    cooldown = 80;
                    setChanged();
                    break;
                }
                switch (name) {
                    case "burning_trap" -> target.setSecondsOnFire(8);
                    case "poison_trap" -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 3, false, false));
                    case "smoke_trap" -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120));
                    case "tar_trap" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3, false, false));
                }
            }
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            ContainerHelper.loadAllItems(tag, fuel);
            burn = Math.max(0, tag.getInt("BurnTime"));
            duration = Math.max(burn, tag.getInt("Duration"));
            temple = tag.getBoolean("InPyramid");
            cooldown = tag.getInt("Timer");
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            ContainerHelper.saveAllItems(tag, fuel);
            tag.putInt("BurnTime", burn);
            tag.putInt("Duration", duration);
            tag.putBoolean("InPyramid", temple);
            tag.putInt("Timer", cooldown);
        }
    }

    static final class TrapMenu extends AbstractContainerMenu {
        private final Container inventory;
        final DataSlot gauge;

        TrapMenu(int id, Inventory bag) {
            this(id, bag, new SimpleContainer(1), DataSlot.standalone());
        }

        TrapMenu(int id, Inventory bag, Container contents, DataSlot gauge) {
            super(MENU.get(), id);
            inventory = contents;
            this.gauge = addDataSlot(gauge);
            addSlot(new Slot(contents, 0, 80, 20) {
                @Override
                public boolean mayPlace(ItemStack stack) { return net.minecraftforge.common.ForgeHooks.getBurnTime(stack, null) >= 10; }
            });
            for (int i = 0; i < 27; i++) addSlot(new Slot(bag, i + 9, 8 + i % 9 * 18, 51 + i / 9 * 18));
            for (int i = 0; i < 9; i++) addSlot(new Slot(bag, i, 8 + i * 18, 109));
        }

        @Override
        public boolean stillValid(Player player) { return inventory.stillValid(player); }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            var slot = slots.get(index);
            if (!slot.hasItem()) return ItemStack.EMPTY;
            var stack = slot.getItem();
            var copy = stack.copy();
            if (index == 0 ? !moveItemStackTo(stack, 1, 37, true) : !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(player, stack);
            return copy;
        }
    }
}
