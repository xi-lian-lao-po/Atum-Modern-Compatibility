package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class PtahsDecadenceEvents {

    private static final ResourceLocation ATUM_IRON_ORE_ID = new ResourceLocation("atum", "iron_ore");
    private static final ResourceLocation ATUM_GOLD_ORE_ID = new ResourceLocation("atum", "gold_ore");

    private static final ResourceLocation MINECRAFT_IRON_ORE_ID = new ResourceLocation("minecraft", "iron_ore");
    private static final ResourceLocation MINECRAFT_GOLD_ORE_ID = new ResourceLocation("minecraft", "gold_ore");

    private PtahsDecadenceEvents() {
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {

        if (!(event.getLevel() instanceof ServerLevel serverLevel)
                || !(event.getPlayer().getMainHandItem().getItem() instanceof PtahsDecadenceItem)) {
            return;
        }

        ResourceLocation sourceId = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock());
        ResourceLocation replacementId;
        if (ATUM_IRON_ORE_ID.equals(sourceId)) {
            replacementId = ATUM_GOLD_ORE_ID;
        } else if (MINECRAFT_IRON_ORE_ID.equals(sourceId)) {
            replacementId = MINECRAFT_GOLD_ORE_ID;
        } else {
            return;
        }

        Block replacement = BuiltInRegistries.BLOCK.getOptional(replacementId).orElse(null);
        if (replacement == null) {
            return;
        }

        List<ItemStack> drops = Block.getDrops(event.getState(), serverLevel, event.getPos(), null);
        if (drops.isEmpty() || serverLevel.getRandom().nextFloat() > 0.5F) {
            return;
        }

        event.setCanceled(true);
        serverLevel.setBlock(event.getPos(), replacement.defaultBlockState(), 3);

        serverLevel.playSound(null, event.getPos(), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
