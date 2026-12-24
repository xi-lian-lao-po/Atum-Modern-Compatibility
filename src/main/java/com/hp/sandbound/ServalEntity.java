package com.hp.sandbound;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

public class ServalEntity extends Cat {

    public ServalEntity(EntityType<? extends ServalEntity> entityType, Level level) {
        super(entityType, level);
        if (!level.isClientSide) entityData.set(COAT,random.nextInt(6));
    }

    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> COAT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(ServalEntity.class,net.minecraft.network.syncher.EntityDataSerializers.INT);

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COAT,0);
    }

    int coat() { return entityData.get(COAT); }

    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AtumCoat",coat());
    }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AtumCoat")) entityData.set(COAT,Math.floorMod(tag.getInt("AtumCoat"),6));
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(goal -> goal instanceof TemptGoal);
        var lure = new ServalTemptGoal(this, 0.6D, this.createBreedingItems(), true);
        ((com.hp.sandbound.mixin.CatCollarAccess)this).atumModernCompat$tempt(lure);
        this.goalSelector.addGoal(4, lure);
    }

    private Ingredient createBreedingItems() {
        Item fish = DesertFauna.item("fish_skeletal");
        return fish == null ? Ingredient.of() : Ingredient.of(fish);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        Item fish = DesertFauna.item("fish_skeletal");
        return fish != null && stack.is(fish);
    }

    @Override
    public ServalEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        ServalEntity child = new ServalEntity(DesertFauna.SERVAL.get(), level);
        if (partner instanceof ServalEntity other) {
            child.entityData.set(COAT,random.nextBoolean()?coat():other.coat());
            if (this.isTame()) {
                child.setOwnerUUID(this.getOwnerUUID());
                child.setTame(true);
                ((com.hp.sandbound.mixin.CatCollarAccess)child).atumModernCompat$inheritCollar(this.random.nextBoolean() ? this.getCollarColor() : other.getCollarColor());
            }
        }
        return child;
    }

    private static final class ServalTemptGoal extends TemptGoal {
        private final ServalEntity serval;

        @Nullable
        private Player selectedPlayer;

        private ServalTemptGoal(ServalEntity serval, double speed, Ingredient items, boolean canScare) {
            super(serval, speed, items, canScare);
            this.serval = serval;
        }

        @Override
        public boolean canUse() {
            return !this.serval.isTame() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.serval.isTame() && super.canContinueToUse();
        }

        @Override
        public void tick() {
            super.tick();
            if (this.selectedPlayer == null && this.mob.getRandom().nextInt(this.adjustedTickDelay(600)) == 0) {
                this.selectedPlayer = this.player;
            } else if (this.mob.getRandom().nextInt(this.adjustedTickDelay(500)) == 0) {
                this.selectedPlayer = null;
            }
        }

        @Override
        protected boolean canScare() {
            return this.selectedPlayer != null && this.selectedPlayer.equals(this.player)
                    ? false : super.canScare();
        }
    }
}
