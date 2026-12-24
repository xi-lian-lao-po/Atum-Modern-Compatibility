package com.hp.sandbound;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class ShusExileItem extends AxeItem implements IArtifact {

    public ShusExileItem() {
        super(NebuArtifactTier.INSTANCE, 4.5F, -2.9F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.SHU;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        Player attacker = event.getEntity();
        if (attacker.level().isClientSide
                || !(event.getTarget() instanceof LivingEntity target)
                || !(attacker.getMainHandItem().getItem() instanceof ShusExileItem)) {
            return;
        }

        if (Float.compare(attacker.getAttackStrengthScale(0.5F), 1.0F) == 0) {
            float radians = attacker.getYRot() * ((float) Math.PI / 180.0F);
            target.knockback(1.5D, Mth.sin(radians), -Mth.cos(radians));
        }
    }
}
