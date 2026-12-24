package com.hp.sandbound;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

// 仅在实体初始化时使用。同优先级行为按传入顺序竞争，不能按类型排序。
record FaunaGoals(PathfinderMob mob) {
    static FaunaGoals start(PathfinderMob mob, int swimPriority) {
        mob.goalSelector.addGoal(swimPriority, new FloatGoal(mob));
        return new FaunaGoals(mob);
    }

    void act(int priority, Goal... goals) {
        for (Goal goal : goals) mob.goalSelector.addGoal(priority, goal);
    }

    void target(int priority, Goal... goals) {
        for (Goal goal : goals) mob.targetSelector.addGoal(priority, goal);
    }

    void avoid(int priority, Class<? extends LivingEntity> danger, float range, double walk, double sprint) {
        act(priority, new AvoidEntityGoal<>(mob, danger, range, walk, sprint));
    }

    void wander(int priority, double speed) {
        act(priority, new WaterAvoidingRandomStrollGoal(mob, speed));
    }

    void observe(int watch, int idle, float range) {
        act(watch, new LookAtPlayerGoal(mob, Player.class, range));
        act(idle, new RandomLookAroundGoal(mob));
    }

    void hunt(int priority, Class<? extends LivingEntity> type) {
        target(priority, new NearestAttackableTargetGoal<>(mob, type, true));
    }

    void retaliateAndHunt(Goal retaliation, boolean huntsUndead) {
        target(1, retaliation);
        hunt(2, Player.class);
        if (huntsUndead) hunt(2, AtumUndeadEntity.class);
    }
}
