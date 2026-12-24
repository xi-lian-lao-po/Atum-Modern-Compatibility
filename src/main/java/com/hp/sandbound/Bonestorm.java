package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

final class Bonestorm extends AtumUndeadEntity implements RangedAttackMob {
    private int hoverTicks;
    private double altitude;
    private int burst;
    private int delay;

    Bonestorm(EntityType<? extends Bonestorm> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    @Override protected void registerGoals() {
        var plan = FaunaGoals.start(this, 1);
        plan.act(2, new RangedAttackGoal(this, 1, 38, 16));
        plan.wander(5, 0.9);
        plan.act(7, new RandomLookAroundGoal(this));
        plan.target(1, new HurtByTargetGoal(this, AtumUndeadEntity.class));
        plan.hunt(2, Player.class);
        plan.hunt(3, SandBandit.class);
    }

    @Override public void aiStep() {
        if (!onGround() && getDeltaMovement().y < 0) setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
        super.aiStep();
        if (level().isClientSide || !isAlive()) return;
        if (isSunBurnTick()) setSecondsOnFire(8);
        if (--hoverTicks <= 0) {
            hoverTicks = 100;
            altitude = 0.5 + random.nextGaussian()*3;
        }
        var target = getTarget();
        if (target == null || !target.isAlive()) { burst = 0; return; }
        if (target.getEyeY() > getEyeY()+altitude) {
            setDeltaMovement(getDeltaMovement().add(0,(0.3-getDeltaMovement().y)*0.3,0));
        }
        if (burst > 0 && --delay <= 0) {
            delay = 5;
            burst--;
            if (getSensing().hasLineOfSight(target)) shootBone(target);
        }
    }

    @Override public void performRangedAttack(LivingEntity target, float distance) {
        shootBone(target);
        delay = 5;
        burst = 2;
    }

    private void shootBone(LivingEntity target) {
        var bone = new Bone(this);
        bone.shoot(target.getX()-bone.getX(), target.getY(0.5)-bone.getY(), target.getZ()-bone.getZ(), 1.35F, 2);
        level().addFreshEntity(bone);
    }

    @Override protected int calculateFallDamage(float distance, float multiplier) { return 0; }

    static final class Bone extends ThrowableItemProjectile {
        Bone(EntityType<? extends Bone> type, Level level) { super(type, level); }
        Bone(Bonestorm owner) { super(DesertMobs.BONE.get(), owner, owner.level()); }
        @Override protected Item getDefaultItem() { return BuiltInRegistries.ITEM.get(OasisBlocks.key("dusty_bone")); }
        @Override protected float getGravity() { return 0; }
        @Override public void tick() {
            super.tick();
            if (!level().isClientSide && tickCount > 120) discard();
        }
        @Override protected void onHitEntity(EntityHitResult hit) {
            if (getOwner() instanceof LivingEntity owner && !level().isClientSide) {
                hit.getEntity().hurt(damageSources().thrown(this,owner), (float)owner.getAttributeValue(Attributes.ATTACK_DAMAGE)*5/3);
            }
        }
        @Override protected void onHit(HitResult hit) {
            super.onHit(hit);
            if (!level().isClientSide) discard();
        }
    }
}
