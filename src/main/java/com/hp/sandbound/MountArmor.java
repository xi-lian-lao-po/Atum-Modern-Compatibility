package com.hp.sandbound;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;

final class MountArmor extends Item {
    final boolean camel;
    private final int defense;

    MountArmor(boolean camel, int defense) {
        super(new Properties().stacksTo(1));
        this.camel = camel;
        this.defense = defense;
    }

    static void equip(Mob mount, ItemStack stack) {
        mount.setItemSlot(EquipmentSlot.CHEST, stack);
        mount.setDropChance(EquipmentSlot.CHEST, 2.0F);
        if (mount.level().isClientSide) return;
        var attribute = mount.getAttribute(Attributes.ARMOR);
        var id = java.util.UUID.fromString("825d1e39-53f6-4adb-a743-91cacc032b4c");
        attribute.removeModifier(id);
        int value = stack.getItem() instanceof HorseArmorItem horse ? horse.getProtection()
                : stack.getItem() instanceof MountArmor gear ? gear.defense : 0;
        if (value > 0) attribute.addTransientModifier(new AttributeModifier(id, "atum.mount_armor", value, AttributeModifier.Operation.ADDITION));
    }
}
