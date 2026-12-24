package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public final class GodforgeBlockEntity extends SidedStorage implements WorldlyContainer {

    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int COOK_TIME_TOTAL = 600;

    private static final int[] SLOTS_TOP = {INPUT_SLOT};
    private static final int[] SLOTS_BOTTOM = {OUTPUT_SLOT, FUEL_SLOT};
    private static final int[] SLOTS_SIDES = {FUEL_SLOT};

    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);

    private int burnTime;
    private int cookTime;
    private int cookTimeTotal = COOK_TIME_TOTAL;

    private final ContainerData godforgeData = new ContainerData() {

        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> GodforgeBlockEntity.this.burnTime;
                case 1 -> GodforgeBlockEntity.this.cookTime;
                case 2 -> GodforgeBlockEntity.this.cookTimeTotal;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> GodforgeBlockEntity.this.burnTime = value;
                case 1 -> GodforgeBlockEntity.this.cookTime = value;
                case 2 -> GodforgeBlockEntity.this.cookTimeTotal = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public GodforgeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.atum.godforge");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new GodforgeMenu(containerId, inventory, this);
    }

    public ContainerData getDataAccess() {
        return this.godforgeData;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null
                && this.level.getBlockEntity(this.getBlockPos()) == this
                && player.level() == this.level
                && player.distanceToSqr(this.getBlockPos().getX() + 0.5D,
                this.getBlockPos().getY() + 0.5D, this.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GodforgeBlockEntity godforge) {
        if (level.isClientSide) {
            return;
        }

        boolean changed = false;

        if (godforge.burnTime > 0) {
            godforge.burnTime--;
            changed = true;
        }

        boolean canSmelt = godforge.canSmelt();

        if (godforge.burnTime <= 0 && canSmelt) {
            int fuelTime = getFuelTime(godforge.items.get(FUEL_SLOT));
            if (fuelTime > 0) {
                godforge.burnTime = fuelTime;
                godforge.consumeFuel();
                changed = true;
            }
        }

        if (godforge.burnTime > 0 && canSmelt) {
            godforge.cookTimeTotal = COOK_TIME_TOTAL;
            godforge.cookTime++;
            changed = true;
            if (godforge.cookTime >= godforge.cookTimeTotal) {
                godforge.cookTime = 0;
                godforge.smelt();
                changed = true;
            }
        } else {

            int previousCookTime = godforge.cookTime;
            godforge.cookTime = Math.max(0, godforge.cookTime - 2);
            changed |= previousCookTime != godforge.cookTime;
            godforge.cookTimeTotal = COOK_TIME_TOTAL;
        }

        God inputGod = getArtifactGod(godforge.items.get(INPUT_SLOT));
        God displayedGod = inputGod == null ? God.ANPUT : inputGod;
        boolean lit = godforge.burnTime > 0;
        BlockState currentState = level.getBlockState(pos);
        BlockState nextState = currentState
                .setValue(GodforgeBlock.GOD, displayedGod)
                .setValue(GodforgeBlock.LIT, lit);
        boolean blockStateChanged = !nextState.equals(currentState);
        if (blockStateChanged) {

            level.setBlock(pos, nextState, Block.UPDATE_CLIENTS);
            changed = true;
        }

        if (changed) {
            godforge.setChanged();
            if (blockStateChanged) {
                godforge.syncToClient();
            }
        }
    }

    private static int getFuelTime(ItemStack fuel) {
        if (!isLavaBucket(fuel)) {
            return 0;
        }
        return net.minecraftforge.common.ForgeHooks.getBurnTime(fuel, null) / 32;
    }

    public static boolean isLavaBucket(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof BucketItem bucket
                && bucket.getFluid().is(FluidTags.LAVA);
    }

    public static boolean isFuelForMenu(ItemStack stack) {
        return isLavaBucket(stack);
    }

    public static boolean isArtifact(ItemStack stack) {
        return getArtifactGod(stack) != null;
    }

    @Nullable
    private static God getArtifactGod(ItemStack stack) {
        return HeatWorks.deity(stack);
    }

    private void consumeFuel() {
        ItemStack fuel = this.items.get(FUEL_SLOT);
        ItemStack remaining = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        this.items.set(FUEL_SLOT, fuel.isEmpty() ? remaining : fuel);
    }

    private boolean canSmelt() {
        ItemStack input = this.items.get(INPUT_SLOT);
        God god = getArtifactGod(input);
        if (god == null) {
            return false;
        }

        ItemStack output = this.items.get(OUTPUT_SLOT);
        if (output.isEmpty()) {
            return true;
        }

        if (!output.is(HeatWorks.shard(god))) {
            return false;
        }
        ItemStack result = new ItemStack(HeatWorks.shard(god), 4);
        int maxCount = Math.min(this.getMaxStackSize(), output.getMaxStackSize());
        return output.getCount() + result.getCount() <= maxCount;
    }

    private void smelt() {
        ItemStack input = this.items.get(INPUT_SLOT);
        God god = getArtifactGod(input);
        if (god == null || !this.canSmelt()) {
            return;
        }

        ItemStack result = new ItemStack(HeatWorks.shard(god), 4);
        ItemStack output = this.items.get(OUTPUT_SLOT);
        if (output.isEmpty()) {
            this.items.set(OUTPUT_SLOT, result);
        } else {
            output.grow(result.getCount());
        }

        input.shrink(1);
    }

    public boolean isBurning() {
        return this.burnTime > 0;
    }

    public int getBurnTime() {
        return this.burnTime;
    }

    public int getCookTime() {
        return this.cookTime;
    }

    public int getCookTimeTotal() {
        return this.cookTimeTotal;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.UP ? SLOTS_TOP : side == Direction.DOWN ? SLOTS_BOTTOM : SLOTS_SIDES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == null) {
            return this.canPlaceItem(slot, stack);
        }
        if (side == Direction.UP) {
            return slot == INPUT_SLOT && isArtifact(stack);
        }
        if (side == Direction.DOWN) {
            return false;
        }
        return slot == FUEL_SLOT && isLavaBucket(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == Direction.DOWN) {
            return slot == OUTPUT_SLOT;
        }
        return side != Direction.UP && slot == FUEL_SLOT;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_SLOT -> isArtifact(stack);
            case FUEL_SLOT -> isLavaBucket(stack);
            default -> false;
        };
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, amount);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = ContainerHelper.takeItem(this.items, slot);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack.copy());
        if (this.items.get(slot).getCount() > this.getMaxStackSize()) {
            this.items.get(slot).setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < this.items.size(); slot++) {
            this.items.set(slot, ItemStack.EMPTY);
        }
        this.setChanged();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.burnTime = tag.getInt("BurnTime");
        this.cookTime = tag.getInt("CookTime");
        this.cookTimeTotal = tag.getInt("CookTimeTotal");
        if (this.cookTimeTotal <= 0) {
            this.cookTimeTotal = COOK_TIME_TOTAL;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("BurnTime", this.burnTime);
        tag.putInt("CookTime", this.cookTime);
        tag.putInt("CookTimeTotal", this.cookTimeTotal);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    public void syncToClient() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

}
