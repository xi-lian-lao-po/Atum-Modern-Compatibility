package com.hp.sandbound;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

final class DesertLights {
    static final Map<String, SimpleParticleType> FLAMES = new LinkedHashMap<>();
    static {
        for (String god : Masonry.GODS) FLAMES.put(god, new SimpleParticleType(false));
        FLAMES.put("nebu", new SimpleParticleType(false));
    }

    static void register(IEventBus bus) {
        var registry = DeferredRegister.create(Registries.PARTICLE_TYPE, "atum");
        FLAMES.forEach((name, type) -> registry.register(name + "_flame", () -> type));
        registry.register(bus);
    }

    static Block torch(String id, boolean wall) {
        String name = wall ? id.substring(5) : id;
        boolean cold = name.endsWith("_unlit");
        var props = Properties.copy(wall ? Blocks.WALL_TORCH : Blocks.TORCH);
        if (wall) props.lootFrom(() -> OasisBlocks.get(name));
        if (!cold) {
            SimpleParticleType flame = name.startsWith("torch_of_") ? FLAMES.get(name.substring(9))
                    : name.equals("nebu_torch") ? FLAMES.get("nebu") : ParticleTypes.FLAME;
            return wall ? new WallTorchBlock(props, flame) : new TorchBlock(props, flame);
        }
        props.lightLevel(state -> 0);
        return wall ? new WallTorchBlock(props, ParticleTypes.FLAME) {
            @Override
            public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {}

            @Override
            public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
                ItemStack held = player.getItemInHand(hand);
                return ignite(id, held, state, level, pos, player, hand);
            }
        } : new TorchBlock(props, ParticleTypes.FLAME) {
            @Override
            public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {}

            @Override
            public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
                ItemStack held = player.getItemInHand(hand);
                return ignite(id, held, state, level, pos, player, hand);
            }
        };
    }

    private static InteractionResult ignite(String id, ItemStack held, BlockState state, Level level, BlockPos pos,
                                                Player player, InteractionHand hand) {
        boolean flint = held.getItem() instanceof FlintAndSteelItem;
        if (!flint && (!(held.getItem() instanceof BlockItem item)
                || item.getBlock().defaultBlockState().getLightEmission(level, pos) <= 0)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && level.setBlockAndUpdate(pos, OasisBlocks.get(id.replace("_unlit", "")).withPropertiesOf(state))) {
            if (flint) held.hurtAndBreak(1, player, e -> e.broadcastBreakEvent(hand));
            level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    static Item item(String id, Block standing) {
        return new StandingAndWallBlockItem(standing, OasisBlocks.get("wall_" + id), new Item.Properties(), Direction.DOWN) {
            @Override
            public InteractionResult useOn(UseOnContext context) {
                Level level = context.getLevel();
                var player = context.getPlayer();
                BlockPos pos = context.getClickedPos();
                if (player == null || !id.endsWith("_unlit") || level.getBlockState(pos).getLightEmission(level, pos) <= 0) {
                    return super.useOn(context);
                }
                if (!level.isClientSide()) {
                    var lit = new ItemStack(OasisBlocks.get(id.replace("_unlit", "")));
                    player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(context.getItemInHand(), player, lit));
                    level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        };
    }
}
