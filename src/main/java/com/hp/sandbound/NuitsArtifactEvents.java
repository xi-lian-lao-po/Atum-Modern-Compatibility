package com.hp.sandbound;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class NuitsArtifactEvents {

    private static final Set<LivingEntity> BLOCKING_ENTITIES =
            Collections.newSetFromMap(new WeakHashMap<>());

    static void markBlocking(LivingEntity entity) {
        synchronized (BLOCKING_ENTITIES) {
            BLOCKING_ENTITIES.add(entity);
        }
    }

    static void clearBlocking(LivingEntity entity) {
        synchronized (BLOCKING_ENTITIES) {
            BLOCKING_ENTITIES.remove(entity);
        }
    }

    private static boolean isTrackedBlocking(LivingEntity entity) {
        synchronized (BLOCKING_ENTITIES) {
            return BLOCKING_ENTITIES.contains(entity);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide
                || !(event.getEntity() instanceof Player player)
                || !player.isBlocking()
                || !isTrackedBlocking(player)) {
            return;
        }

        if (player.getRandom().nextFloat() > 0.25F) {
            return;
        }

        Entity directSource = event.getSource().getDirectEntity();
        if (!(directSource instanceof LivingEntity attacker)) {
            return;
        }

        clearBlocking(player);
        ItemStack blockingStack = player.getUseItem();
        if (blockingStack.getItem() instanceof NuitsIreItem) {
            boolean empowered = player.getMainHandItem().getItem() instanceof NuitsQuarterItem;
            NuitsArtifactEffects.apply(attacker, player, MobEffects.WITHER, empowered);
        } else if (blockingStack.getItem() instanceof NuitsQuarterItem) {
            boolean empowered = player.getMainHandItem().getItem() instanceof NuitsIreItem;
            NuitsArtifactEffects.apply(attacker, player, MobEffects.WEAKNESS, empowered);
        }
    }

    private NuitsArtifactEvents() {
    }
}
