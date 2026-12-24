package com.hp.sandbound;

import java.util.UUID;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BegGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public class DesertWolfEntity extends Wolf implements net.minecraft.world.entity.Saddleable {
    private static final EntityDataAccessor<ItemStack> SADDLE = SynchedEntityData.defineId(DesertWolfEntity.class, EntityDataSerializers.ITEM_STACK);

    ItemStack saddle() { return entityData.get(SADDLE); }
    @Override public boolean isSaddled() { return !saddle().isEmpty(); }
    @Override public boolean isSaddleable() { return isTame() && isAlpha() && !isBaby() && isAlive(); }
    @Override public void equipSaddle(net.minecraft.sounds.SoundSource source) { equipSaddle(new ItemStack(Items.SADDLE), source); }
    public void equipSaddle(ItemStack stack, net.minecraft.sounds.SoundSource source) {
        entityData.set(SADDLE,stack.copyWithCount(1));
        if (source != null && !stack.isEmpty()) playSound(getSaddleSoundEvent(),0.5F,1);
    }
    @Override protected void dropEquipment() {
        super.dropEquipment();
        if (isSaddled()) {
            spawnAtLocation(saddle().copy());
            equipSaddle(ItemStack.EMPTY,null);
        }
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand) {
        if (isOwnedBy(player) && isSaddleable() && !isVehicle()) {
            var stack=player.getItemInHand(hand);
            if (player.isSecondaryUseActive()) {
                if (!level().isClientSide) player.openMenu(new SimpleMenuProvider((id,bag,owner) ->
                        new WolfGear(id,bag,new WolfGear.Gear(this),getId()),getDisplayName()));
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            int slot = stack.is(Items.SADDLE) ? 0 : 1;
            if (WolfGear.valid(slot,stack) && (slot==0 ? !isSaddled() : getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty())) {
                if (!level().isClientSide) {
                    new WolfGear.Gear(this).setItem(slot,stack.copyWithCount(1));
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (isSaddled() && stack.isEmpty()) {
                if (!level().isClientSide) {
                    setOrderedToSit(false);
                    player.startRiding(this);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }
        return super.mobInteract(player,hand);
    }

    @Override public LivingEntity getControllingPassenger() {
        if (isSaddled() && getFirstPassenger() instanceof Player rider && isOwnedBy(rider)) return rider;
        return super.getControllingPassenger();
    }
    @Override protected void tickRidden(Player rider,Vec3 input) {
        super.tickRidden(rider,input);
        setRot(rider.getYRot(),rider.getXRot()*0.5F);
        yRotO=yBodyRot=yHeadRot=getYRot();
    }
    @Override protected Vec3 getRiddenInput(Player rider,Vec3 input) {
        return new Vec3(rider.xxa*0.55,0,rider.zza<0 ? rider.zza*0.25 : rider.zza);
    }
    @Override protected float getRiddenSpeed(Player rider) { return (float)getAttributeValue(Attributes.MOVEMENT_SPEED); }
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(DesertWolfEntity.class, EntityDataSerializers.INT);

    private static final java.util.Map<Level, Long> LAST_ALPHA = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    public DesertWolfEntity(EntityType<? extends DesertWolfEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 6;
        setMaxUpStep(1.1F);
        this.updateWolfAttributes();
    }

    @Override
    protected void registerGoals() {
        var plan = FaunaGoals.start(this, 1);
        plan.act(2, new SitWhenOrderedToGoal(this));
        plan.act(3, new AvoidEntityGoal<>(this, DesertWolfEntity.class, 8, 0.6, 1, this::fleesAlpha));
        plan.avoid(3, Llama.class, 24, 0.6, 1.2);
        plan.act(3, new AvoidEntityGoal<>(this, CamelEntity.class, 24, 0.6, 1.2, camel -> !isAlpha()));
        plan.act(4, new LeapAtTargetGoal(this, 0.4F));
        plan.act(5, new MeleeAttackGoal(this, 1, true));
        plan.act(6, new FollowOwnerWithoutAlphaGoal(this, 1, 10, 2));
        plan.act(7, new BreedGoal(this, 1));
        plan.wander(8, 0.4);
        plan.act(9, new BegGoal(this, 8));
        plan.observe(10, 10, 8);

        plan.target(1, wildTarget(Player.class, 0), wildTarget(AtumUndeadEntity.class, 10),
                new OwnerHurtByTargetGoal(this));
        plan.target(2, new OwnerHurtTargetGoal(this));
        plan.target(3, new HurtByTargetGoal(this).setAlertOthers());
        plan.target(4, new NonTameRandomTargetGoal<>(this, Animal.class, false, Wolf.PREY_SELECTOR));
        plan.target(5, wildTarget(AbstractSkeleton.class, 10));
    }

    private boolean fleesAlpha(LivingEntity threat) {
        return isTame() && !isAlpha() && threat instanceof DesertWolfEntity wolf && wolf.isAlpha();
    }

    private <T extends LivingEntity> NearestAttackableTargetGoal<T> wildTarget(Class<T> type, int interval) {
        return new NearestAttackableTargetGoal<>(this, type, interval, false, false, ignored -> !isTame());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_VARIANT, 0);
        entityData.define(SADDLE, ItemStack.EMPTY);
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                         MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, net.minecraft.nbt.CompoundTag spawnTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, spawnData, spawnTag);
        boolean alpha;
        synchronized (LAST_ALPHA) {
            alpha = DesertConfig.ALPHA.enabled().get() && this.random.nextDouble() <= 0.25D
                && level.getLevel().getGameTime() > LAST_ALPHA.getOrDefault(level.getLevel(), -3L) + 2;
            if (alpha) LAST_ALPHA.put(level.getLevel(),level.getLevel().getGameTime());
        }
        this.setAlpha(alpha);
        this.xpReward = alpha ? 12 : 6;
        this.setHealth(this.getMaxHealth());
        if (alpha) DesertConfig.ALPHA.apply(this);
        return result;
    }

    public int packRank() {
        return this.entityData.get(DATA_VARIANT);
    }

    public void setPackRank(int variant) {
        this.entityData.set(DATA_VARIANT, variant);
        this.updateWolfAttributes();
    }

    public boolean isAlpha() {
        return this.packRank() == 1;
    }

    private void setAlpha(boolean alpha) {
        this.setPackRank(alpha ? 1 : 0);
    }

    private void updateWolfAttributes() {
        float currentHealth = this.getHealth();
        float maxHealthValue = this.getWolfMaxHealth();
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(maxHealthValue);
        }
        AttributeInstance attackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null) {
            attackDamage.setBaseValue(this.getWolfAttack());
        }
        if (currentHealth > maxHealthValue) {
            this.setHealth(maxHealthValue);
        }
    }

    @Override
    public void setTame(boolean tame) {
        var previousHealth = getAttribute(Attributes.MAX_HEALTH).getBaseValue();
        var previousAttack = getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue();
        float health = getHealth();
        super.setTame(tame);
        if (getPersistentData().getBoolean("AtumStatsApplied")) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(previousHealth);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(previousAttack);
            setHealth(health);
        }
        if (isTame()) {
            this.stopBeingAngry();
        }
        if (isAlpha() && getPersistentData().getBoolean("AtumStatsApplied")) {
            if (!level().isClientSide && isTame() && !getPersistentData().getBoolean("AtumTamedHealth")) {
                var max = getAttribute(Attributes.MAX_HEALTH);
                if (max.getBaseValue()==DesertConfig.ALPHA.health().get()) max.setBaseValue(DesertConfig.TAMED_ALPHA.get());
                getPersistentData().putBoolean("AtumTamedHealth",true);
            }
            return;
        }
        this.updateWolfAttributes();
    }

    @Override protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
        return isAlpha() ? OasisBlocks.key("entities/desert_wolf_alpha") : super.getDefaultLootTable();
    }

    private float getWolfMaxHealth() {
        if (this.isTame()) {
            return this.isAlpha() ? 36.0F : 20.0F;
        }
        return this.isAlpha() ? 24.0F : 12.0F;
    }

    private double getWolfAttack() {
        return this.isAlpha() ? 8.0D : 4.0D;
    }

    @Override
    public boolean canMate(Animal otherAnimal) {
        if (otherAnimal == this || !this.isTame() || !(otherAnimal instanceof DesertWolfEntity other)
                || !other.isTame() || other.isOrderedToSit()) {
            return false;
        }
        return this.isInLove() && other.isInLove();
    }

    @Override
    public DesertWolfEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        DesertWolfEntity child = new DesertWolfEntity(DesertFauna.DESERT_WOLF.get(), level);
        UUID owner = this.getOwnerUUID();
        if (owner != null) {
            child.setOwnerUUID(owner);
            child.setTame(true);
            child.stopBeingAngry();
            child.setHealth(8.0F);
        }
        return child;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        if (this.isAlpha()) {
            return fallDistance > 5.0F && super.causeFallDamage(fallDistance, damageMultiplier, damageSource);
        }
        return fallDistance > 2.5F && super.causeFallDamage(fallDistance, damageMultiplier, damageSource);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 6;
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof Creeper || target instanceof Ghast) {
            return false;
        }
        if (target instanceof DesertWolfEntity other && other.isTame() && other.getOwner() == owner) {
            return false;
        }
        if (target instanceof Player targetPlayer && owner instanceof Player ownerPlayer
                && !ownerPlayer.canHarmPlayer(targetPlayer)) {
            return false;
        }
        if (target instanceof AbstractHorse horse && horse.isTamed()) {
            return false;
        }
        return !(target instanceof Cat cat) || !cat.isTame();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_VARIANT, tag.getInt("Variant"));
        super.readAdditionalSaveData(tag);
        MountArmor.equip(this, getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
        if (isAlpha() && !level().isClientSide && !getPersistentData().getBoolean("AtumStatsApplied")) {
            if (DesertConfig.ALPHA.enabled().get()) DesertConfig.ALPHA.apply(this);
            else setAlpha(false);
        }
        if (tag.contains("AtumSaddle")) java.util.Optional.of(ItemStack.of(tag.getCompound("AtumSaddle"))).filter(s -> s.is(Items.SADDLE)).ifPresent(s -> equipSaddle(s,null));
        if (this.getHealth() > this.getMaxHealth()) {
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", this.packRank());
        if (isSaddled()) tag.put("AtumSaddle",saddle().save(new CompoundTag()));
    }

    private static final class FollowOwnerWithoutAlphaGoal extends FollowOwnerGoal {
        private final DesertWolfEntity wolf;

        private FollowOwnerWithoutAlphaGoal(DesertWolfEntity wolf, double speed, float startDistance, float stopDistance) {
            super(wolf, speed, startDistance, stopDistance, false);
            this.wolf = wolf;
        }

        @Override
        public boolean canUse() {
            return !this.wolf.isAlpha() && super.canUse();
        }

    }
}
