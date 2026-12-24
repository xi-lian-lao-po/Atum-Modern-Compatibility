package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;

final class SunStone extends Block {
    SunStone() {
        super(Properties.copy(Blocks.STONE).noLootTable().pushReaction(PushReaction.DESTROY));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.AGE_3, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AGE_3);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, 60 + level.getRandom().nextInt(61));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(BlockStateProperties.AGE_3);
        if (age >= 3) level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
        else {
            level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.AGE_3, age + 1));
            level.scheduleTick(pos, this, 20 + random.nextInt(21));
        }
    }
}
