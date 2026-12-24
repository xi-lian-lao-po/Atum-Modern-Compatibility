package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fluids.capability.IFluidHandler;

@EventBusSubscriber(modid=Sandbound.MOD_ID)
final class DesertRules {
    @SubscribeEvent static void immunity(LivingHurtEvent event) {
        var entity=event.getEntity();
        if (event.getSource().is(DamageTypes.DROWN) && (entity instanceof AtumUndeadEntity
                || entity instanceof TempleMobs.Guardian || entity instanceof TempleMobs.Pharaoh)) event.setCanceled(true);
    }

    @SubscribeEvent static void spawn(MobSpawnEvent.PositionCheck event) {
        var type=event.getEntity().getType();
        if (type!=EntityType.CAT && type!=EntityType.PHANTOM) return;
        if (event.getLevel().getLevel().dimension()==BasinPortal.ATUM && (event.getSpawnType()==MobSpawnType.NATURAL
                || event.getSpawnType()==MobSpawnType.CHUNK_GENERATION)) event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    @SubscribeEvent static void desertSoil(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getLevel() instanceof ServerLevel level)
                || level.dimension()!=BasinPortal.ATUM || !DesertConfig.DRY_SOIL.get()) return;
        var state=event.getPlacedBlock();
        if (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM) || state.is(Blocks.FARMLAND)) {
            level.setBlockAndUpdate(event.getPos(),OasisBlocks.get("sand").defaultBlockState());
        }
    }

    @SubscribeEvent static void use(PlayerInteractEvent.RightClickBlock event) {
        var level=event.getLevel();
        var pos=event.getPos();
        var state=level.getBlockState(pos);
        var stack=event.getItemStack();
        if (level.dimension()==BasinPortal.ATUM && stack.is(Items.WHEAT_SEEDS) && state.getBlock() instanceof FarmBlock) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        if (!(stack.getItem() instanceof net.minecraft.world.item.DyeableLeatherItem armor) || !armor.hasCustomColor(stack)) return;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("atum") || !(id.getPath().startsWith("wanderer_") || id.getPath().startsWith("desert_"))) return;
        if (armor.getColor(stack) == 0xe2e5e5) return;
        if (state.is(Blocks.WATER_CAULDRON)) {
            if (!level.isClientSide) LayeredCauldronBlock.lowerFillLevel(state,level,pos);
        } else {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) return;
            var tank = blockEntity.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,event.getFace()).orElse(null);
            if (tank==null) return;
            var water=tank.drain(250,IFluidHandler.FluidAction.SIMULATE);
            if (water.getAmount()!=250 || !water.getFluid().is(FluidTags.WATER)) return;
            if (!level.isClientSide && tank.drain(water,IFluidHandler.FluidAction.EXECUTE).getAmount()!=250) return;
        }
        if (!level.isClientSide) {
            armor.clearColor(stack);
            event.getEntity().awardStat(Stats.CLEAN_ARMOR);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
