package com.hp.sandbound;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

public class ScarabEntity extends net.minecraft.world.entity.monster.Monster {
    @Override public net.minecraft.world.entity.MobType getMobType() {
        return net.minecraft.world.entity.MobType.ARTHROPOD;
    }

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(
            ScarabEntity.class,
            EntityDataSerializers.INT);

    private static final String VARIANT_TAG = "Variant";

    public ScarabEntity(EntityType<? extends ScarabEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        var plan = FaunaGoals.start(this, 1);
        plan.act(2, new MeleeAttackGoal(this, 1, false));
        plan.wander(3, 1);
        plan.act(5, new SeekShelter());
        plan.observe(7, 8, 8);
        plan.retaliateAndHunt(new HurtByTargetGoal(this).setAlertOthers(), false);
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            @Nullable SpawnGroupData spawnData, net.minecraft.nbt.CompoundTag spawnTag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, spawnData, spawnTag);
        boolean golden = DesertConfig.GOLDEN.enabled().get() && random.nextDouble() <= 0.002;
        setVariant(golden ? 1 : 0);
        if (golden) DesertConfig.GOLDEN.apply(this);
        return result;
    }

    static void release(net.minecraft.world.level.block.state.BlockState state, net.minecraft.server.level.ServerLevel level,
                        net.minecraft.core.BlockPos pos,net.minecraft.world.item.ItemStack tool) {
        if (!state.getValue(OasisBlocks.OCCUPIED) ||
                !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS) ||
                net.minecraft.world.item.enchantment.EnchantmentHelper.hasSilkTouch(tool)) return;
        var beetle=DesertFauna.SCARAB.get().create(level);
        if (beetle==null) return;
        beetle.moveTo(pos,0,0);
        beetle.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.EVENT,null, null);
        if (level.addFreshEntity(beetle)) beetle.spawnAnim();
    }

    // 藏身与游走争用移动控制权，避免在战斗、浮水或寻路时强制移除实体。
    private final class SeekShelter extends RandomStrollGoal {
        @Nullable private BlockPos shelter;

        SeekShelter() {
            super(ScarabEntity.this, 1, 10);
        }

        @Nullable
        private BlockPos findShelter() {
            if (getVariant() != 0 || hasCustomName() || isPersistenceRequired()) return null;
            if (random.nextInt(10) != 0 || !ForgeEventFactory.getMobGriefingEvent(level(), ScarabEntity.this)) return null;
            BlockPos center = BlockPos.containing(getX(), getY() + 0.5, getZ());
            BlockPos adjacent = center.relative(Direction.getRandom(random));
            var host = level().getBlockState(adjacent);
            return host.hasProperty(OasisBlocks.OCCUPIED) && !host.getValue(OasisBlocks.OCCUPIED) ? adjacent : null;
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || !getNavigation().isDone()) return false;
            shelter = findShelter();
            return shelter != null || super.canUse();
        }

        @Override
        public void start() {
            if (shelter == null) {
                super.start();
                return;
            }
            var block = level().getBlockState(shelter);
            if (!block.hasProperty(OasisBlocks.OCCUPIED) || block.getValue(OasisBlocks.OCCUPIED)) return;
            if (!level().setBlock(shelter, block.setValue(OasisBlocks.OCCUPIED, true), 3)) return;
            spawnAnim();
            discard();
        }

        @Override
        public boolean canContinueToUse() {
            return shelter == null && super.canContinueToUse();
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_VARIANT, 0);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setVariant(tag.getInt(VARIANT_TAG));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(VARIANT_TAG, this.getVariant());
    }

    @Override protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
        return getVariant() == 1 ? OasisBlocks.key("entities/scarab_golden") : super.getDefaultLootTable();
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, variant);
        xpReward = variant == 1 ? 30 : 3;
    }

    
}
