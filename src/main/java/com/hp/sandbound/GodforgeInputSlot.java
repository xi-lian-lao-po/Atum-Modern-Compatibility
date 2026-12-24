package com.hp.sandbound;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class GodforgeInputSlot extends Slot {

    public GodforgeInputSlot(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return GodforgeBlockEntity.isArtifact(stack);
    }
}
