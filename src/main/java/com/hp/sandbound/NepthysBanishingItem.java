package com.hp.sandbound;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class NepthysBanishingItem extends SwordItem implements IArtifact {

    public NepthysBanishingItem() {
        super(NebuArtifactTier.INSTANCE, 3, -2.4F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.NEPTHYS;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (ArtifactStrike.matches(event, NepthysBanishingItem.class, true)
                && event.getEntity().getMobType() == net.minecraft.world.entity.MobType.UNDEAD) {
            event.setAmount(event.getAmount() * 2.0F);
        }
    }
}
