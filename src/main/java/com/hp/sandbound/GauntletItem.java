package com.hp.sandbound;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;

public abstract class GauntletItem extends SwordItem {

    protected GauntletItem(Item.Properties properties) {
        super(NebuArtifactTier.INSTANCE, 2, -2.2F, properties);
    }
}
