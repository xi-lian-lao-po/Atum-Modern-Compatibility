package com.hp.sandbound;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class AtemArtifactEvents {

    private AtemArtifactEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.START) return;

        Player player = event.player;
        ArtifactArmor.tick(player);
        AtemsProtectionItem.updateBlockingState(player);
        if (!event.player.level().isClientSide() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            AtemArmor.tickRecallCooldown(serverPlayer);
            AtemsProtectionItem.tickImmunity(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        AtemArmor.protectFromLethalDamage(event);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        AtemsProtectionItem.handleLivingHurt(event);
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        ArtifactArmor.reduceLeggingsKnockback(event);
    }
}
