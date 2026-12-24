package com.hp.sandbound;

import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;

public class AtemsWillItem extends SwordItem implements IArtifact {

    public AtemsWillItem() {
        super(NebuArtifactTier.INSTANCE, 3, -2.4F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.ATEM;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getRandom().nextDouble() <= 0.15D) {
            int duration = Mth.nextInt(attacker.getRandom(), 5, 20) * 20;
            attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 0, false, false));
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
