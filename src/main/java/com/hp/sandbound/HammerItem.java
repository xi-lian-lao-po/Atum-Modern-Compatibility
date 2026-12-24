package com.hp.sandbound;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;

public abstract class HammerItem extends SwordItem {

    protected HammerItem(Item.Properties properties) {
        super(NebuArtifactTier.INSTANCE, 17, -3.55F, properties);
    }

    protected void onStun(LivingEntity target) {
        GebArtifactEvents.applyStun(target, 40);
    }
}
