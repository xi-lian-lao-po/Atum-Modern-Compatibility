package com.hp.sandbound;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;

public class TarantulaEntity extends net.minecraft.world.entity.monster.Monster {
    @Override public net.minecraft.world.entity.MobType getMobType() {
        return net.minecraft.world.entity.MobType.ARTHROPOD;
    }

    private static final EntityDataAccessor<Byte> DATA_CLIMBING = SynchedEntityData.defineId(
            TarantulaEntity.class,
            EntityDataSerializers.BYTE);

    public TarantulaEntity(EntityType<? extends TarantulaEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 5;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        var plan = FaunaGoals.start(this, 1);
        plan.act(3, new LeapAtTargetGoal(this, 0.4F));
        plan.act(4, new TarantulaAttackGoal(this));
        plan.wander(5, 0.8);
        plan.observe(6, 6, 8);
        plan.retaliateAndHunt(new HurtByTargetGoal(this, TarantulaEntity.class), true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.setClimbing(this.horizontalCollision);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_CLIMBING, (byte) 0);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean successful = super.doHurtTarget(target);
        if (successful && target instanceof LivingEntity livingTarget) {
            Difficulty difficulty = this.level().getDifficulty();
            int duration = difficulty == Difficulty.NORMAL ? 80 : difficulty == Difficulty.HARD ? 160 : 0;
            if (duration > 0) {
                livingTarget.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration));
            }
        }
        return successful;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    public boolean isClimbing() {
        return (this.entityData.get(DATA_CLIMBING) & 1) != 0;
    }

    public void setClimbing(boolean climbing) {
        byte flags = this.entityData.get(DATA_CLIMBING);
        if (climbing) {
            flags = (byte) (flags | 1);
        } else {
            flags = (byte) (flags & -2);
        }
        this.entityData.set(DATA_CLIMBING, flags);
    }

    @Override
    public boolean onClimbable() {
        return this.isClimbing();
    }




    private static final class TarantulaAttackGoal extends MeleeAttackGoal {
        private TarantulaAttackGoal(TarantulaEntity tarantula) {
            super(tarantula, 1.0D, true);
        }

        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            return mob.getSensing().hasLineOfSight(target) ? 4.0F + target.getBbWidth() : -1;
        }
    }
}
