package com.hp.sandbound;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

final class Scarab extends Item {
    Scarab() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || entity.tickCount % 5 != 0) return false;
        if (level.dimension() != Level.OVERWORLD && level.dimension() != BasinPortal.ATUM) return false;
        if (!DesertConfig.ALLOW_CREATION.get()) return false;
        var water = entity.blockPosition();
        if (!level.getBlockState(water).is(Blocks.WATER)) water = water.below();
        if (!level.getBlockState(water).is(Blocks.WATER) || level.getServer().getLevel(BasinPortal.ATUM) == null) return false;
        Basin basin = Basin.find(level, water, Blocks.WATER);
        if (basin == null || !basin.activate(level, false)) return false;
        stack.shrink(1);
        if (stack.isEmpty()) entity.discard();
        level.playSound(null, basin.center(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8F, 1.0F);
        return true;
    }
}
