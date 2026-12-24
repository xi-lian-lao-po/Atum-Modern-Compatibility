package com.hp.sandbound;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

abstract class HeatMenu extends AbstractContainerMenu {
    private static final int COLUMNS = 9;
    private static final int BACKPACK = 3 * COLUMNS;
    private int playerStart;
    private int hotbarStart;

    HeatMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    // 从已注册的机器槽位推导背包边界，避免把窑炉与神炉的索引混用。
    final void addInventory(Inventory inventory, int top) {
        playerStart = slots.size();
        hotbarStart = playerStart + BACKPACK;
        for (int i = 0; i < BACKPACK + COLUMNS; i++) {
            boolean hotbar = i >= BACKPACK;
            int y = top + (hotbar ? 58 : (i / COLUMNS) * 18);
            int index = hotbar ? i - BACKPACK : i + COLUMNS;
            addSlot(new Slot(inventory, index, 8 + i % COLUMNS * 18, y));
        }
    }

    abstract boolean fromPlayer(ItemStack stack, int index);

    final boolean swapInventoryRow(ItemStack stack, int index) {
        int start = index < hotbarStart ? hotbarStart : playerStart;
        int end = index < hotbarStart ? slots.size() : hotbarStart;
        return moveItemStackTo(stack, start, end, false);
    }

    @Override
    public final ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = getSlot(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;

        ItemStack remainder = source.getItem();
        ItemStack before = remainder.copy();
        boolean extracting = index < playerStart;
        boolean moved = extracting
                ? moveItemStackTo(remainder, playerStart, slots.size(), true)
                : fromPlayer(remainder, index);
        if (!moved || remainder.getCount() >= before.getCount()) return ItemStack.EMPTY;

        if (extracting) source.onQuickCraft(remainder, before);
        if (remainder.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, remainder);
        return before;
    }

    public abstract int getBurnProgressionScaled();
    public abstract int getCookProgressionScaled();
    public abstract boolean isBurning();
}
