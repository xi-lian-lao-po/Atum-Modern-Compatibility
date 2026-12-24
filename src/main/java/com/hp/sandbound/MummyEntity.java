package com.hp.sandbound;



import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class MummyEntity extends AtumUndeadEntity {
    private boolean processingFireTick;

    private static final AttributeModifier SPEED_BOOST_BURNING = new AttributeModifier(
            java.util.UUID.fromString("e7dddf28-0fb9-57f2-892a-a5eddd56cb13"), "atum.burning_speed",
            0.1D,
            AttributeModifier.Operation.ADDITION);

    public MummyEntity(EntityType<? extends MummyEntity> entityType, Level level) {
        super(entityType, level);
        if (this.getNavigation() instanceof GroundPathNavigation groundPathNavigation) {
            groundPathNavigation.setCanOpenDoors(true);
        }
        this.xpReward = 8;
        this.setCanPickUpLoot(false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        patrol(new MeleeAttackGoal(this, 1, false), new NearestAttackableTargetGoal<>(this, Player.class, true), true);
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide() && this.isAlive() && this.isSunBurnTick()) {
            this.setSecondsOnFire(8);
        }

        super.aiStep();

        AttributeInstance movementSpeed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!level().isClientSide() && movementSpeed != null) {
            if (this.isOnFire()) {
                if (!movementSpeed.hasModifier(SPEED_BOOST_BURNING)) {
                    movementSpeed.addTransientModifier(SPEED_BOOST_BURNING);
                }
            } else if (movementSpeed.hasModifier(SPEED_BOOST_BURNING)) {
                movementSpeed.removeModifier(SPEED_BOOST_BURNING.getId());
            }
        }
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
        boolean fireDamage = source.is(DamageTypeTags.IS_FIRE);
        if (this.processingFireTick && fireDamage) {
            amount += 1.0F;
        }
        if (fireDamage) {
            amount += 1.0F;
        }
        if (this.isOnFire()) {
            amount = (int) ((double) amount * 1.5D);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ZOMBIE_STEP, 0.15F, 1.0F);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean successful = super.doHurtTarget(target);
        if (successful) {
            Difficulty difficulty = this.level().getDifficulty();
            int difficultyId = difficulty.getId();
            if (this.isOnFire() && this.getRandom().nextFloat() < difficultyId * 0.4F) {
                target.setSecondsOnFire(2 * difficultyId);
            }
            if (target instanceof LivingEntity livingTarget) {
                livingTarget.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
            }
        }
        return successful;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }
}
