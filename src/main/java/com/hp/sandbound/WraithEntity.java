package com.hp.sandbound;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class WraithEntity extends AtumUndeadEntity {
    private static final EntityDataAccessor<Byte> DATA_CLIMBING = SynchedEntityData.defineId(
            WraithEntity.class,
            EntityDataSerializers.BYTE);

    private final int cycleTime;
    private int cycleHeight;

    public WraithEntity(EntityType<? extends WraithEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 6;
        this.setCanPickUpLoot(false);
        this.cycleTime = (int) (Math.random() * 40.0D + 80.0D);
        this.cycleHeight = (int) (Math.random() * this.cycleTime);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        patrol(new WraithAttackGoal(this, 1), new WraithTargetGoal(this, Player.class, true), false);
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
    public void aiStep() {
        if (this.isAlive() && this.isSunBurnTick()) {
            this.setSecondsOnFire(8);
        }
        if (!this.level().isClientSide) {
            ++this.cycleHeight;
            if (this.cycleHeight >= this.cycleTime) {
                this.cycleHeight = 0;
            }
        }
        super.aiStep();
    }

    @Override
    protected int calculateFallDamage(float fallDistance, float damageMultiplier) {
        return 0;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean successful = super.doHurtTarget(target);
        if (successful && this.getRandom().nextDouble() <= 0.175D && target instanceof LivingEntity livingTarget
                && !livingTarget.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            livingTarget.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
        }
        return successful;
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

    private static final class WraithTargetGoal extends NearestAttackableTargetGoal<Player> {
        private final WraithEntity wraith;

        private WraithTargetGoal(WraithEntity wraith, Class<Player> targetClass, boolean mustSee) {
            super(wraith, targetClass, mustSee);
            this.wraith = wraith;
        }

        @Override
        public boolean canUse() {
            return this.wraith.getLightLevelDependentMagicValue() < 0.5F && super.canUse();
        }
    }

    private static final class WraithAttackGoal extends MeleeAttackGoal {
        private final WraithEntity wraith;

        private WraithAttackGoal(WraithEntity wraith, double speedModifier) {
            super(wraith, speedModifier, false);
            this.wraith = wraith;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.wraith.getLightLevelDependentMagicValue() >= 0.5F
                    && this.wraith.getRandom().nextInt(100) == 0) {
                this.wraith.setTarget(null);
                return false;
            }
            return super.canContinueToUse();
        }

        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            return mob.getSensing().hasLineOfSight(target) ? 4.0F + target.getBbWidth() : -1;
        }
    }
}
