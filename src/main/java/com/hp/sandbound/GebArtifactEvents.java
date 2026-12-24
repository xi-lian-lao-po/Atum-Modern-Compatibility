package com.hp.sandbound;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class GebArtifactEvents {

    private static final AttributeModifier STUN_MODIFIER = new AttributeModifier(
            java.util.UUID.fromString("d4a54c4e-7281-5fe4-8cca-4439a453cc4b"), "atum.hammer_stun", -1000.0D, AttributeModifier.Operation.ADDITION);

    private static final Map<LivingEntity, Integer> STUN = new WeakHashMap<>();

    private GebArtifactEvents() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof Player player) || player.level().isClientSide) {
            return;
        }

        LivingEntity target = event.getEntity();
        if (ArtifactStrike.matches(event, HammerItem.class, true)
                && player.getMainHandItem().getItem() instanceof HammerItem hammer) {
            AttributeInstance movementSpeed = target.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movementSpeed != null && !movementSpeed.hasModifier(STUN_MODIFIER)) {
                movementSpeed.addTransientModifier(STUN_MODIFIER);
                hammer.onStun(target);
            }
        }

        ItemStack heldStack = player.getMainHandItem();
        if (heldStack.getItem() instanceof GebsUndoingItem
                && Artifacts.stone(target)
                && !player.getCooldowns().isOnCooldown(heldStack.getItem())) {
            event.setAmount(event.getAmount() * 2.0F);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }

        Integer remaining = STUN.get(entity);
        if (remaining == null) {
            return;
        }

        AttributeInstance movementSpeed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movementSpeed == null || !movementSpeed.hasModifier(STUN_MODIFIER)) {
            STUN.remove(entity);
            return;
        }
        if (remaining <= 1) {
            movementSpeed.removeModifier(STUN_MODIFIER);
            STUN.remove(entity);
        } else {
            STUN.put(entity, remaining - 1);
        }
    }

    static void applyStun(LivingEntity target, int duration) {
        STUN.put(target, duration);
    }
}
