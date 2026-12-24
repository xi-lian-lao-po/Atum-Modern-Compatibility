package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class GebsToilItem extends ShovelItem implements IArtifact {

    public GebsToilItem() {
        super(NebuArtifactTier.INSTANCE, 2.0F, -3.0F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.GEB;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        boolean mined = super.mineBlock(stack, level, state, pos, entity);
        if (level instanceof ServerLevel server && entity instanceof Player miner) {
            rewardDigging(server, miner, pos);
        }
        return mined;
    }

    private static void rewardDigging(ServerLevel level, Player miner, BlockPos block) {
        miner.getFoodData().addExhaustion(-0.005F);
        if (level.getRandom().nextFloat() > 0.1F) return;
        ExperienceOrb.award(level, Vec3.atLowerCornerOf(block), 1);
    }
}
