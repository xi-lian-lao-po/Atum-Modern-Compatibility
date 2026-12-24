package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;

final class SandBandit extends PatrollingMonster implements RangedAttackMob {
    private net.minecraft.server.level.ServerBossEvent bar;
    private java.util.UUID marked;

    static boolean enabled(EntityType<?> type) {
        var stats = profile(type);
        return stats == null || stats.enabled().get();
    }

    private static DesertConfig.MobStats profile(EntityType<?> type) {
        if (type == DesertMobs.WARLORD.get()) return DesertConfig.WARLORD;
        if (type == DesertMobs.SERGEANT.get()) return DesertConfig.SERGEANT;
        return type == DesertMobs.ASSASSIN.get() ? DesertConfig.ASSASSIN : null;
    }

    void mark(Player player) {
        marked = player.getUUID();
        setTarget(player);
    }

    SandBandit(EntityType<? extends SandBandit> type, Level level) {
        super(type, level);
        xpReward = 5;
        if (type == DesertMobs.WARLORD.get()) {
            xpReward = 80;
            setPersistenceRequired();
            bar = new net.minecraft.server.level.ServerBossEvent(getDisplayName(), net.minecraft.world.BossEvent.BossBarColor.RED,
                    net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
        }
    }

    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return getType() == DesertMobs.ASSASSIN.get() ? new net.minecraft.world.entity.ai.navigation.WallClimberNavigation(this, level)
                : super.createNavigation(level);
    }

    @Override public boolean onClimbable() {
        return getType() == DesertMobs.ASSASSIN.get() && horizontalCollision || super.onClimbable();
    }

    @Override public void tick() {
        if (level() instanceof net.minecraft.server.level.ServerLevel server) {
            var stats = profile(getType());
            if (stats != null) stats.apply(this);
            if (bar != null) {
                bar.setProgress(net.minecraft.util.Mth.clamp(getHealth()/getMaxHealth(),0,1));
                bar.setName(getDisplayName());
            }
            if (marked != null && tickCount%10 == 0 && server.getEntity(marked) instanceof Player player) {
                if (player.isAlive() && canAttack(player)) setTarget(player);
                else marked = null;
            }
        }
        super.tick();
    }

    @Override public void startSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bar != null) bar.addPlayer(player);
    }
    @Override public void stopSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bar != null) bar.removePlayer(player);
    }
    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (marked != null) tag.putUUID("MarkedTarget",marked);
    }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        marked = tag.hasUUID("MarkedTarget") ? tag.getUUID("MarkedTarget") : null;
    }

    @Override public void die(net.minecraft.world.damagesource.DamageSource source) {
        boolean alreadyDead=dead;
        super.die(source);
        if (!alreadyDead && dead && !level().isClientSide && getType()==DesertMobs.SERGEANT.get()
                && source.getEntity() instanceof Player killer && random.nextFloat()<0.1F)
            killer.addEffect(new net.minecraft.world.effect.MobEffectInstance(Marked.MARK.get(),1020,0,false,false,true),this);
    }

    @Override public boolean doHurtTarget(Entity target) {
        boolean success = super.doHurtTarget(target);
        if (success && target instanceof LivingEntity victim) {
            if (getType() == DesertMobs.ASSASSIN.get()) victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.POISON, 100), this);
        }
        return success;
    }

    @Override protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
        return getType() == DesertMobs.WARLORD.get() ? OasisBlocks.key("entities/warlord") : super.getDefaultLootTable();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedBowAttackGoal<>(this, 1.0, 24, 15));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.05, false) {
            @Override public boolean canUse() {
                return !(getMainHandItem().getItem() instanceof BowItem) && super.canUse();
            }
        });
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(0, new HurtByTargetGoal(this, SandBandit.class).setAlertOthers());
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, AtumUndeadEntity.class, true));
    }

    @Override
    public SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType type, SpawnGroupData group, net.minecraft.nbt.CompoundTag spawnTag) {
        var result = super.finalizeSpawn(level, difficulty, type, group, spawnTag);
        if (getMainHandItem().isEmpty()) populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return result;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        if (profile(getType()) != null) {
            boolean assassin = getType() == DesertMobs.ASSASSIN.get();
            setItemSlot(EquipmentSlot.MAINHAND, TempleMobs.gear(assassin ? "dagger_poison" : "iron_scimitar"));
            if (!assassin) setItemSlot(EquipmentSlot.OFFHAND, getType()==DesertMobs.SERGEANT.get() ? new ItemStack(net.minecraft.world.item.Items.SHIELD) : TempleMobs.gear("iron_scimitar"));
            return;
        }
        boolean archer = getType() == DesertMobs.NOMAD.get();
        boolean twoHanded = getType() == DesertMobs.BARBARIAN.get() || !archer && random.nextInt(4) == 0;
        String weapon = archer ? "short_bow" : twoHanded ? "iron_greatsword" : "iron_scimitar";
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BuiltInRegistries.ITEM.get(OasisBlocks.key(weapon))));
        if (!archer && !twoHanded) setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(BuiltInRegistries.ITEM.get(OasisBlocks.key("brigand_shield"))));
    }

    @Override
    public boolean canBeLeader() {
        return false;
    }

    @Override
    public boolean canFireProjectileWeapon(ProjectileWeaponItem weapon) {
        return weapon instanceof BowItem;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (level().isClientSide() || target == null || !target.isAlive() || target.level() != level()) return;
        ItemStack bow = getMainHandItem();
        if (!(bow.getItem() instanceof BowItem)) return;
        var arrow = ProjectileUtil.getMobArrow(this, getProjectile(bow), power);
        double x = target.getX() - getX();
        double z = target.getZ() - getZ();
        double y = target.getY(1.0 / 3.0) - arrow.getY() + Math.hypot(x, z) * 0.2;
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) * power);
        arrow.shoot(x, y, z, 1.6F, 14 - 4 * level().getDifficulty().getId());
        if (level().addFreshEntity(arrow)) playSound(SoundEvents.SKELETON_SHOOT, 1, 1);
    }
}
