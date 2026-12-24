package com.hp.sandbound;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;

public abstract class DaggerItem extends SwordItem {

    protected DaggerItem(Item.Properties properties) {
        super(NebuArtifactTier.INSTANCE, 2, -2.0F, properties);
    }
}
