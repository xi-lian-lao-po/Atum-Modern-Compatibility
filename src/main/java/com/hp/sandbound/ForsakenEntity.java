package com.hp.sandbound;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class ForsakenEntity extends AtumUndeadEntity {
    private boolean processingFireTick;

    public ForsakenEntity(EntityType<? extends ForsakenEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 6;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        patrol(new MeleeAttackGoal(this, 1, false), new NearestAttackableTargetGoal<>(this, Player.class, true), false);
    }

    @Override
    public void aiStep() {
        if (this.isAlive() && this.isSunBurnTick()) {
            this.setSecondsOnFire(8);
        }
        super.aiStep();
    }

    @Override
    public void baseTick() {
        this.processingFireTick = true;
        try {
            super.baseTick();
        } finally {
            this.processingFireTick = false;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.processingFireTick && source.is(DamageTypeTags.IS_FIRE)) {
            amount = 0.5F;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

}
