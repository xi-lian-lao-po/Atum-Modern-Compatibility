package com.hp.sandbound;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GodforgeFuelSlot extends Slot {

    public GodforgeFuelSlot(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return GodforgeBlockEntity.isLavaBucket(stack) || stack.is(Items.BUCKET);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.is(Items.BUCKET) || GodforgeBlockEntity.isLavaBucket(stack) ? 1 : super.getMaxStackSize(stack);
    }
}
