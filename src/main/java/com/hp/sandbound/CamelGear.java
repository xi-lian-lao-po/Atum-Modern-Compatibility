package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.minecraftforge.registries.RegistryObject;

final class CamelGear extends AbstractContainerMenu {
    static final RegistryObject<MenuType<CamelGear>> MENU = TempleTrap.MENUS.register("camel",
            () -> new MenuType<>(CamelGear::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    private final CamelEntity camel;
    private final DataSlot low = addDataSlot(DataSlot.standalone());
    private final DataSlot high = addDataSlot(DataSlot.standalone());
    private final Container cargo;

    CamelGear(int id, Inventory bag) { this(id, bag, null); }

    CamelGear(int id, Inventory bag, CamelEntity mount) {
        super(MENU.get(), id);
        camel = mount;
        cargo = mount == null ? new SimpleContainer(27) : mount.cargo;
        if (mount != null) {
            low.set((short)mount.getId());
            high.set(mount.getId() >> 16);
        }
        Container saddle = mount == null ? new SimpleContainer(1) : mount.saddleInventory();
        Container armor = mount == null ? new SimpleContainer(1) : new SimpleContainer(1) {
            @Override public ItemStack getItem(int slot) { return mount.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST); }
            @Override public boolean isEmpty() { return getItem(0).isEmpty(); }
            @Override public void setItem(int slot, ItemStack stack) { MountArmor.equip(mount, stack); setChanged(); }
            @Override public ItemStack removeItemNoUpdate(int slot) {
                var stack = getItem(slot);
                setItem(slot, ItemStack.EMPTY);
                return stack;
            }
            @Override public ItemStack removeItem(int slot, int count) {
                return count > 0 ? removeItemNoUpdate(slot) : ItemStack.EMPTY;
            }
        };
        int[] x = {62,80,98,35,125};
        for (int i=0; i<5; i++) {
            int index = i;
            addSlot(new Slot(i == 0 ? saddle : i == 1 ? armor : cargo, Math.max(0, i-2), x[i], 64) {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return valid(index, stack) && (index < 3 || emptySide(index-3));
                }
                @Override public boolean mayPickup(Player player) {
                    if (index >= 3) return emptySide(index-3);
                    return index != 1 || player.isCreative() || !EnchantmentHelper.hasBindingCurse(getItem());
                }
            });
        }
        for (int i=0; i<24; i++) {
            int side = i/12;
            addSlot(new Slot(cargo, 3+i, 8+side*90+(i%4)*18, 86+(i%12)/4*18) {
                @Override public boolean isActive() { return hasBox(side); }
                @Override public boolean mayPlace(ItemStack stack) { return isActive(); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
            });
        }
        for (int i=0; i<27; i++) addSlot(new Slot(bag, i+9, 8+i%9*18, 154+i/9*18));
        for (int i=0; i<9; i++) addSlot(new Slot(bag,i,8+i*18,212));
    }

    int entityId() { return (high.get()<<16) | (low.get()&65535); }
    boolean hasBox(int side) { return !cargo.getItem(1+side).isEmpty(); }

    private boolean emptySide(int side) {
        for (int i=3+side*12; i<15+side*12; i++) if (!cargo.getItem(i).isEmpty()) return false;
        return true;
    }

    static DyeColor carpet(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof WoolCarpetBlock rug) return rug.getColor();
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("atum") && id.getPath().startsWith("linen_carpet_")
                ? DyeColor.byName(id.getPath().substring("linen_carpet_".length()), null) : null;
    }

    static boolean valid(int slot, ItemStack stack) {
        return switch (slot) {
            case 0 -> stack.is(Items.SADDLE);
            case 1 -> stack.getItem() instanceof HorseArmorItem || stack.getItem() instanceof MountArmor armor && armor.camel;
            case 2 -> carpet(stack)!=null;
            case 3,4 -> stack.is(OasisBlocks.get("palm_crate").asItem()) || stack.is(OasisBlocks.get("deadwood_crate").asItem());
            default -> false;
        };
    }

    @Override public boolean stillValid(Player player) {
        return camel == null || camel.isAlive() && camel.isTamed() && !camel.isBaby() && camel.level()==player.level()
                && camel.distanceToSqr(player)<64 && (!camel.isVehicle() || camel.hasPassenger(player));
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index<0 || index>=slots.size()) return ItemStack.EMPTY;
        var from = slots.get(index);
        if (!from.hasItem() || !from.mayPickup(player)) return ItemStack.EMPTY;
        var stack = from.getItem();
        var original = stack.copy();
        boolean moved = false;
        if (index<29) moved = moveItemStackTo(stack,29,65,true);
        else {
            for (int i=0; i<5 && !moved; i++) {
                if (!slots.get(i).hasItem() && slots.get(i).mayPlace(stack)) moved = moveItemStackTo(stack,i,i+1,false);
            }
            if (!moved) {
                if (hasBox(0)) moved = moveItemStackTo(stack,5,17,false);
                if (!stack.isEmpty() && hasBox(1)) moved |= moveItemStackTo(stack,17,29,false);
            }
            if (!moved) moved = index<56 ? moveItemStackTo(stack,56,65,false) : moveItemStackTo(stack,29,56,false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) from.setByPlayer(ItemStack.EMPTY);
        else from.setChanged();
        from.onTake(player,stack);
        return original;
    }
}
