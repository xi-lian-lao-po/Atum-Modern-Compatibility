package com.hp.sandbound;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.level.Level;

public class CamelSpitEntity extends LlamaSpit {
    @Override protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hit) {
        if (!level().isClientSide && getOwner() instanceof CamelEntity camel) {
            hit.getEntity().hurt(damageSources().mobProjectile(this,camel),
                    (float)camel.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)*0.5F);
        }
    }

    public CamelSpitEntity(EntityType<? extends CamelSpitEntity> entityType, Level level) {
        super(entityType, level);
    }

}
