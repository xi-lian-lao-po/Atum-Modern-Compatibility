package com.hp.sandbound;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;

public final class HorusAscensionItem extends GauntletItem implements IArtifact {

    public HorusAscensionItem() {
        super(new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.HORUS;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && ArtifactStrike.matches(attacker, target, true)) {
            knockUp(target, attacker);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    private static void knockUp(LivingEntity target, LivingEntity attacker) {
        if (target.level().isClientSide || Artifacts.stone(target)) {
            return;
        }

        double deltaX = target.getX() - attacker.getX();
        double deltaZ = target.getZ() - attacker.getZ();
        double horizontalDistance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        if (horizontalDistance <= 1.0E-6D) {
            return;
        }

        Vec3 motion = target.getDeltaMovement();
        target.setDeltaMovement(
                motion.x + deltaX / horizontalDistance * 0.5D,
                Math.min(motion.y + 1.5D, 0.9D),
                motion.z + deltaZ / horizontalDistance * 0.5D);
    }
}
