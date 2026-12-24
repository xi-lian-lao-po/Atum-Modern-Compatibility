package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

public final class GodforgeMenu extends HeatMenu {

    private static final int MACHINE_SLOT_COUNT = 3;

    @Nullable
    private final GodforgeBlockEntity godforge;

    private final Container godforgeInventory;

    private final ContainerData godforgeData;

    public GodforgeMenu(int containerId, Inventory inventory, BlockPos blockPos) {
        this(containerId, inventory, findGodforge(inventory, blockPos));
    }

    public GodforgeMenu(int containerId, Inventory inventory, GodforgeBlockEntity godforge) {
        super(HeatWorks.FORGE_MENU.get(), containerId);
        this.godforge = godforge;
        this.godforgeInventory = godforge == null ? new SimpleContainer(MACHINE_SLOT_COUNT) : godforge;
        this.godforgeData = godforge == null ? new SimpleContainerData(3) : godforge.getDataAccess();
        this.godforgeInventory.startOpen(inventory.player);

        this.addSlot(new GodforgeInputSlot(this.godforgeInventory, GodforgeBlockEntity.INPUT_SLOT, 56, 17));

        this.addSlot(new GodforgeFuelSlot(this.godforgeInventory, GodforgeBlockEntity.FUEL_SLOT, 56, 53));

        this.addSlot(new GodforgeResultSlot(this.godforgeInventory, GodforgeBlockEntity.OUTPUT_SLOT, 116, 35));

        addInventory(inventory, 84);
        this.addDataSlots(this.godforgeData);
    }

    @Nullable
    private static GodforgeBlockEntity findGodforge(Inventory inventory, BlockPos blockPos) {
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(blockPos);
        return blockEntity instanceof GodforgeBlockEntity godforge ? godforge : null;
    }

    @Override
    boolean fromPlayer(ItemStack stack, int index) {
        int destination;
        if (GodforgeBlockEntity.isArtifact(stack)) destination = GodforgeBlockEntity.INPUT_SLOT;
        else if (GodforgeBlockEntity.isFuelForMenu(stack)) destination = GodforgeBlockEntity.FUEL_SLOT;
        else return swapInventoryRow(stack, index);
        return moveItemStackTo(stack, destination, destination + 1, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.godforge != null && this.godforge.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.godforgeInventory.stopOpen(player);
    }

    public int getBurnProgressionScaled() {
        int total = this.godforgeData.get(2);
        return total == 0 ? 0 : this.godforgeData.get(0) * 13 / total;
    }

    public int getCookProgressionScaled() {
        int total = this.godforgeData.get(2);
        return total == 0 ? 0 : this.godforgeData.get(1) * 24 / total;
    }

    public boolean isBurning() {
        return this.godforgeData.get(0) > 0;
    }
}
