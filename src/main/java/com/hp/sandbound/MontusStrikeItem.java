package com.hp.sandbound;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class MontusStrikeItem extends AxeItem implements IArtifact {

    public MontusStrikeItem() {
        super(NebuArtifactTier.INSTANCE, 5.1F, -2.6F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.MONTU;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 7200;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && !player.level().isClientSide) {
            if (ArtifactStrike.matches(player, target, true)) {
                Level level = player.level();
                float damage = 1.0F
                        + EnchantmentHelper.getDamageBonus(player.getMainHandItem(), target.getMobType())
                        * (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                float yawRadians = player.getYRot() * ((float) Math.PI / 180.0F);
                AABB area = target.getBoundingBox().inflate(2.0D, 0.25D, 2.0D);

                for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (nearby == player
                            || nearby == target
                            || player.isAlliedTo(nearby)
                            || player.distanceToSqr(nearby) >= 12.0D) {
                        continue;
                    }

                    nearby.knockback(
                            1 + EnchantmentHelper.getKnockbackBonus(player),
                            Mth.sin(yawRadians),
                            -Mth.cos(yawRadians));
                    nearby.hurt(player.damageSources().playerAttack(player), damage);
                    level.playSound(
                            null,
                            player.getX(),
                            player.getY(),
                            player.getZ(),
                            SoundEvents.PLAYER_ATTACK_SWEEP,
                            SoundSource.PLAYERS,
                            1.0F,
                            1.0F);
                }
            }
        }

        return super.hurtEnemy(stack, target, attacker);
    }
}
