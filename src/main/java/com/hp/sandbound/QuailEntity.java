package com.hp.sandbound;

import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;

public class QuailEntity extends Animal {
    private Ingredient temptationItems;

    public float wingRotation;
    public float destPos;
    public float oFlapSpeed;
    public float oFlap;
    public float wingRotDelta = 1.0F;
    private static final int SEARCH_RADIUS = 8;
    private static final int FOLLOW_RADIUS = 11;
    private int eggLayTime = nextEggDelay();

    private QuailEntity flockLeader;
    private int groupSize = 1;

    public QuailEntity(EntityType<? extends QuailEntity> entityType, Level level) {
        super(entityType, level);
        this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
    }

    @Override
    protected void registerGoals() {
        var plan = FaunaGoals.start(this, 0);
        plan.act(1, new PanicGoal(this, 1.6));
        plan.avoid(2, Player.class, 8, 1.4, 1.6);
        plan.avoid(2, Wolf.class, 10, 1.3, 1.6);
        plan.avoid(2, DesertWolfEntity.class, 10, 1.3, 1.6);
        plan.avoid(2, Monster.class, 4, 1, 1.4);
        plan.act(3, new BreedGoal(this, 1));
        plan.act(4, new TemptGoal(this, 1, getTemptationItems(), false));
        plan.act(5, new FlockTravel(), new FollowParentGoal(this, 1.1));
        plan.wander(6, 1);
        plan.observe(7, 8, 6);
    }

    private Ingredient getTemptationItems() {
        if (this.temptationItems == null) {
            this.temptationItems = Ingredient.of(
                    DesertFauna.item("flax_seeds"), DesertFauna.item("emmer_seeds"), Items.WHEAT_SEEDS, Items.PUMPKIN_SEEDS, Items.MELON_SEEDS, Items.BEETROOT_SEEDS);
        }
        return this.temptationItems;
    }

    @Override
    public QuailEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return new QuailEntity(DesertFauna.QUAIL.get(), level);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return this.getTemptationItems().test(stack);
    }

    public int getMaxFlockSize() {
        return 6;
    }

    public boolean hasFlockLeader() {
        return this.flockLeader != null && this.flockLeader.isAlive();
    }

    public QuailEntity addToFlock(QuailEntity leader) {
        if (leader == this || flockLeader == leader || isFlockLeader()
                || leader.hasFlockLeader() || leader.groupSize >= leader.getMaxFlockSize()) return leader;
        leaveGroup();
        flockLeader = leader;
        leader.groupSize++;
        return leader;
    }

    public void leaveGroup() {
        if (flockLeader == null) return;
        if (flockLeader.groupSize > 1) flockLeader.groupSize--;
        flockLeader = null;
    }

    public boolean canGroupGrow() {
        return groupSize > 1 && groupSize < getMaxFlockSize();
    }

    private List<QuailEntity> localBirds() {
        return level().getEntitiesOfClass(QuailEntity.class, getBoundingBox().inflate(SEARCH_RADIUS));
    }

    @Override
    public void tick() {
        super.tick();
        if (groupSize > 1 && level().random.nextInt(200) == 1 && localBirds().size() <= 1) {
            groupSize = 1;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        updateFlight(onGround());
        if (level().isClientSide || isBaby() || !isAlive()) return;
        if (--eggLayTime > 0) return;
        float pitch = 1 + 0.2F * (random.nextFloat() - random.nextFloat());
        playSound(SoundEvents.CHICKEN_EGG, 1, pitch);
        spawnAtLocation(DesertFauna.item("quail_egg"));
        eggLayTime = nextEggDelay();
    }

    private int nextEggDelay() {
        return 6000 + random.nextInt(6000);
    }

    private void updateFlight(boolean landed) {
        oFlap = wingRotation;
        oFlapSpeed = destPos;
        if (landed) {
            destPos = Math.max(0, destPos - 0.3F);
        } else {
            destPos = 1;
            wingRotDelta = Math.max(1, wingRotDelta);
            Vec3 velocity = getDeltaMovement();
            if (velocity.y < 0) setDeltaMovement(velocity.multiply(1, 0.6, 1));
        }
        wingRotDelta *= 0.9F;
        wingRotation += 2 * wingRotDelta;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EggLayTime")) {
            this.eggLayTime = tag.getInt("EggLayTime");
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EggLayTime", this.eggLayTime);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, net.minecraft.world.damagesource.DamageSource damageSource) {
        return false;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
                                         net.minecraft.world.entity.MobSpawnType spawnType, @Nullable SpawnGroupData spawnData, net.minecraft.nbt.CompoundTag spawnTag) {
        if (spawnData == null) {
            spawnData = new GroupData(this);
        } else if (spawnData instanceof GroupData groupData) {
            this.addToFlock(groupData.flockLeader);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnData, spawnTag);
    }

    public boolean isFlockLeader() {
        return this.groupSize > 1;
    }

    public boolean inRangeOfFlockLeader() {
        return this.hasFlockLeader() && this.distanceToSqr(this.flockLeader) <= FOLLOW_RADIUS * FOLLOW_RADIUS;
    }

    public void moveToFlockLeader() {
        if (this.hasFlockLeader()) {
            this.getNavigation().moveTo(this.flockLeader, 1.0D);
        }
    }

    public void addToFlock(Stream<QuailEntity> birds) {
        birds.filter(QuailEntity::unattached).filter(bird -> bird != this)
                .limit(Math.max(0, getMaxFlockSize() - groupSize)).forEach(bird -> bird.addToFlock(this));
    }

    private boolean unattached() {
        return isAlive() && !isFlockLeader() && !hasFlockLeader();
    }

    // 先补已有的群，再由发起搜索的个体领队。已有领队不能同时成为另一群的成员。
    private void assembleFlock() {
        var birds = localBirds();
        QuailEntity leader = this;
        for (var candidate : birds) {
            if (candidate.isAlive() && candidate.canGroupGrow()) {
                leader = candidate;
                break;
            }
        }
        leader.addToFlock(birds.stream());
    }

    private final class FlockTravel extends Goal {
        private int searchDelay = nextSearch();
        private int routeDelay;

        private int nextSearch() {
            return 200 + random.nextInt(20);
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFlockLeader()) return false;
            if (!hasFlockLeader() && searchDelay-- <= 0) {
                searchDelay = nextSearch();
                assembleFlock();
            }
            return hasFlockLeader();
        }

        @Override
        public boolean canContinueToUse() {
            return inRangeOfFlockLeader();
        }

        @Override
        public void start() {
            routeDelay = 0;
        }

        @Override
        public void stop() {
            leaveGroup();
        }

        @Override
        public void tick() {
            if (routeDelay-- > 0) return;
            routeDelay = 9;
            moveToFlockLeader();
        }
    }

    public static final class GroupData extends AgeableMob.AgeableMobGroupData {
        private final QuailEntity flockLeader;

        private GroupData(QuailEntity flockLeader) {
            super(true);
            this.flockLeader = flockLeader;
        }
    }
}
