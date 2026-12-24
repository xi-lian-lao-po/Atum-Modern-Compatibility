package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

public final class KilnMenu extends HeatMenu {

    private static final int MACHINE_SLOT_COUNT = 9;

    @Nullable
    private final KilnBlockEntity kiln;

    private final Container kilnInventory;

    private final ContainerData kilnData;

    public KilnMenu(int containerId, Inventory inventory, BlockPos blockPos) {
        this(containerId, inventory, findKiln(inventory, blockPos));
    }

    public KilnMenu(int containerId, Inventory inventory, KilnBlockEntity kiln) {
        super(HeatWorks.KILN_MENU.get(), containerId);
        this.kiln = kiln;
        this.kilnInventory = kiln == null ? new SimpleContainer(MACHINE_SLOT_COUNT) : kiln;
        this.kilnData = kiln == null ? new SimpleContainerData(4) : kiln.getDataAccess();
        this.kilnInventory.startOpen(inventory.player);

        for (int lane = 0; lane < 4; lane++) {
            addSlot(new Slot(kilnInventory, lane, 71 + lane % 2 * 18, 15 + lane / 2 * 18));
        }
        addSlot(new KilnFuelSlot(kilnInventory, 4, 36, 48));
        for (int lane = 0; lane < 4; lane++) {
            addSlot(new KilnResultSlot(inventory.player, kilnInventory, 5 + lane,
                    71 + lane % 2 * 18, 63 + lane / 2 * 18, kiln));
        }
        addInventory(inventory, 110);
        this.addDataSlots(this.kilnData);
    }

    @Nullable
    private static KilnBlockEntity findKiln(Inventory inventory, BlockPos blockPos) {
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(blockPos);
        return blockEntity instanceof KilnBlockEntity kiln ? kiln.getPrimary() : null;
    }

    @Override
    boolean fromPlayer(ItemStack stack, int index) {
        if (KilnBlockEntity.isValidItemForSlot(4, stack)) return moveItemStackTo(stack, 4, 5, false);
        if (KilnBlockEntity.isValidItemForSlot(0, stack)) return moveItemStackTo(stack, 0, 4, false);
        return swapInventoryRow(stack, index);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.kiln != null && this.kiln.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.kilnInventory.stopOpen(player);
    }

    public int getBurnProgressionScaled() {
        int duration = this.kilnData.get(1);
        return duration == 0 ? 0 : this.kilnData.get(0) * 13 / duration;
    }

    public int getCookProgressionScaled() {
        int total = this.kilnData.get(3);
        return total == 0 ? 0 : this.kilnData.get(2) * 8 / total;
    }

    public boolean isBurning() {
        return this.kilnData.get(0) > 0;
    }
}
