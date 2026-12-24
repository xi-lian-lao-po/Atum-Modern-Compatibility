package com.hp.sandbound;

class DesertShield extends net.minecraft.world.item.ShieldItem {
    DesertShield(Properties properties) { super(properties); }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(EquipmentRenderer.itemRenderer());
    }
}
