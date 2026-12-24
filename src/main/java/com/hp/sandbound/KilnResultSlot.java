package com.hp.sandbound;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public final class KilnResultSlot extends Slot {

    private final Player player;

    @Nullable
    private final KilnBlockEntity kiln;

    private int removeCount;

    public KilnResultSlot(Player player, Container container, int slot, int x, int y,
                          @Nullable KilnBlockEntity kiln) {
        super(container, slot, x, y);
        this.player = player;
        this.kiln = kiln;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public ItemStack remove(int amount) {
        if (this.hasItem()) {
            this.removeCount += Math.min(amount, this.getItem().getCount());
        }
        return super.remove(amount);
    }

    @Override
    public void onTake(Player player, ItemStack stack) {
        this.checkTakeAchievements(stack);
        super.onTake(player, stack);
    }

    @Override
    protected void onQuickCraft(ItemStack stack, int amount) {
        this.removeCount += amount;
        this.checkTakeAchievements(stack);
    }

    @Override
    protected void checkTakeAchievements(ItemStack stack) {
        // 快捷转移已通过 onQuickCraft 结算过一次，随后 onTake 不再触发第二次熔炼事件。
        if (this.removeCount <= 0) return;
        stack.onCraftedBy(this.player.level(), this.player, this.removeCount);
        if (this.player instanceof ServerPlayer serverPlayer && this.kiln != null) {
            this.kiln.popExperience(serverPlayer);
        }
        this.removeCount = 0;
        net.minecraftforge.event.ForgeEventFactory.firePlayerSmeltedEvent(this.player, stack);
    }
}
