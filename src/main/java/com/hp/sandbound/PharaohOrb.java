package com.hp.sandbound;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

final class PharaohOrb extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> GOD = SynchedEntityData.defineId(PharaohOrb.class, EntityDataSerializers.INT);
    private float damage;

    PharaohOrb(EntityType<? extends PharaohOrb> type, Level level) { super(type, level); }
    PharaohOrb(TempleMobs.Pharaoh boss) {
        super(TempleMobs.ORB.get(), boss, boss.level());
        entityData.set(GOD, Masonry.GODS.indexOf(boss.god()));
        damage = (float)boss.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) * (god().equals("montu") ? 1.5F : 0.75F);
    }

    String god() { return Masonry.GODS.get(entityData.get(GOD)); }
    @Override protected void defineSynchedData() { entityData.define(GOD, 0); }
    @Override protected float getGravity() { return 0; }
    @Override public void tick() {
        super.tick();
        if (tickCount > 120 && !level().isClientSide) discard();
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide || !(hit.getEntity() instanceof LivingEntity target)
                || !(getOwner() instanceof LivingEntity owner) || target == owner || owner.isAlliedTo(target)) return;
        if (!target.hurt(damageSources().indirectMagic(this, owner), damage)) return;
        switch (god()) {
            case "anput" -> target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 80, 1), owner);
            case "anubis" -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1), owner);
            case "atem" -> target.addEffect(new MobEffectInstance(MobEffects.HARM, 1), owner);
            case "geb" -> target.knockback(0.55, owner.getX()-target.getX(), owner.getZ()-target.getZ());
            case "horus" -> target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 1), owner);
            case "isis" -> owner.heal(10);
            case "nuit" -> target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), owner);
            case "nepthys" -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120), owner);
            case "ptah" -> target.knockback(0.6, target.getX()-owner.getX(), target.getZ()-owner.getZ());
            case "ra" -> target.setSecondsOnFire(3);
            case "seth" -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 100), owner);
            case "shu" -> {
                target.push(0, 0.5 * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0);
                target.hurtMarked = true;
            }
            case "tefnut" -> target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100), owner);
        }
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) discard();
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Power", damage);
        tag.putInt("Divinity", entityData.get(GOD));
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("Power");
        entityData.set(GOD, Math.floorMod(tag.getInt("Divinity"), Masonry.GODS.size()));
    }
}
