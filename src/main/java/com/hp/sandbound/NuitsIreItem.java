package com.hp.sandbound;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class NuitsIreItem extends NuitsKhopeshItem implements IArtifact {

    public NuitsIreItem() {
        super();
    }

    @Override
    public God getGod() {
        return God.NUIT;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getRandom().nextFloat() <= 0.25F) {
            boolean empowered = attacker.getOffhandItem().getItem() instanceof NuitsQuarterItem;
            NuitsArtifactEffects.apply(target, attacker, MobEffects.WITHER, empowered);
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
