package com.hp.sandbound;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class GebsMightItem extends HammerItem implements IArtifact {

    public GebsMightItem() {
        super(new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.GEB;
    }

    @Override
    protected void onStun(LivingEntity target) {
        GebArtifactEvents.applyStun(target, 80);
    }
}
