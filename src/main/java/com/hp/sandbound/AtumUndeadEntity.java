package com.hp.sandbound;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public class AtumUndeadEntity extends Monster {
    @Override public net.minecraft.world.entity.MobType getMobType() {
        return net.minecraft.world.entity.MobType.UNDEAD;
    }

    protected AtumUndeadEntity(EntityType<? extends AtumUndeadEntity> entityType, Level level) {
        super(entityType, level);
    }

    // 近战亡灵共用巡逻和索敌规则，幽灵有自己的玩家筛选逻辑。
    protected final void patrol(Goal attack, Goal playerTarget, boolean mummy) {
        var plan = FaunaGoals.start(this, 0);
        plan.act(1, attack);
        plan.act(6, new MoveTowardsRestrictionGoal(this, 1));
        plan.wander(7, 1);
        plan.observe(8, 8, 8);
        plan.target(0, new HurtByTargetGoal(this, mummy ? MummyEntity.class : AtumUndeadEntity.class));
        plan.target(1, playerTarget);
        plan.hunt(1, SandBandit.class);
        if (!mummy) plan.hunt(1, TempleMobs.Guardian.class);
        plan.hunt(2, Wolf.class);
        plan.hunt(2, ZombifiedPiglin.class);
        if (!mummy) plan.hunt(2, TarantulaEntity.class);
    }
}
