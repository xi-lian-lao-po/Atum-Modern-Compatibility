package com.hp.sandbound;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class SethsStingItem extends SwordItem implements IArtifact {

    public SethsStingItem() {
        super(NebuArtifactTier.INSTANCE, 2, -2.0F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.SETH;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (ArtifactStrike.matches(event, SethsStingItem.class, true)) {
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.POISON, 80, 2));
        }
    }
}
