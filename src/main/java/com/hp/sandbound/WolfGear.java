package com.hp.sandbound;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.RegistryObject;

final class WolfGear extends AbstractContainerMenu {
    static final RegistryObject<MenuType<WolfGear>> MENU = TempleTrap.MENUS.register("desert_wolf",
            () -> new MenuType<>(WolfGear::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    private final Container contents;
    final DataSlot entity;

    WolfGear(int id, Inventory bag) { this(id,bag,new SimpleContainer(2),0); }

    WolfGear(int id, Inventory bag, Container gear, int wolfId) {
        super(MENU.get(),id);
        contents = gear;
        entity = addDataSlot(DataSlot.standalone());
        entity.set(wolfId);
        for (int i=0; i<2; i++) {
            int index = i;
            addSlot(new Slot(contents, i, 8, 18+i*18) {
                @Override public boolean mayPlace(ItemStack stack) { return valid(index,stack); }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        for (int i=0; i<27; i++) addSlot(new Slot(bag, i+9, 8+i%9*18, 84+i/9*18));
        for (int i=0; i<9; i++) addSlot(new Slot(bag,i,8+i*18,142));
    }

    static boolean valid(int index, ItemStack stack) {
        return index==0 ? stack.is(Items.SADDLE) : stack.getItem() instanceof MountArmor armor && !armor.camel;
    }
    @Override public boolean stillValid(Player player) { return contents.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int slot) {
        if (slot < 0 || slot >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        var from=slots.get(slot);
        var stack=from.getItem();
        if (stack.isEmpty() || !from.mayPickup(player)) return ItemStack.EMPTY;
        var before=stack.copy();
        if (!(slot<2 ? moveItemStackTo(stack,2,38,true) : moveItemStackTo(stack,0,2,false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) from.set(ItemStack.EMPTY);
        else from.setChanged();
        from.onTake(player,stack);
        return before;
    }

    // 界面直接读写实体装备，不能在关闭菜单时把旧副本再覆盖回去。
    record Gear(DesertWolfEntity wolf) implements Container {
        @Override public int getContainerSize() { return 2; }
        @Override public boolean isEmpty() { return getItem(0).isEmpty() && getItem(1).isEmpty(); }
        @Override public ItemStack getItem(int slot) { return slot == 0 ? wolf.saddle() : wolf.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST); }
        @Override public ItemStack removeItem(int slot,int amount) {
            return amount>0 ? removeItemNoUpdate(slot) : ItemStack.EMPTY;
        }
        @Override public ItemStack removeItemNoUpdate(int slot) {
            var previous=getItem(slot);
            setItem(slot,ItemStack.EMPTY);
            return previous;
        }
        @Override public void setItem(int slot,ItemStack stack) {
            if (!stack.isEmpty() && !valid(slot,stack)) return;
            if (slot==0) wolf.equipSaddle(stack,null);
            else MountArmor.equip(wolf, stack);
        }
        @Override public void setChanged() {}
        @Override public void clearContent() { removeItemNoUpdate(0); removeItemNoUpdate(1); }
        @Override public boolean stillValid(Player player) {
            return wolf.isAlive() && wolf.isOwnedBy(player) && wolf.isAlpha() && wolf.distanceToSqr(player)<64 && !wolf.isVehicle();
        }
    }
}
