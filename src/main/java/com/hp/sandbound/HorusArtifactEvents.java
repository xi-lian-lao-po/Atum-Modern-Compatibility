package com.hp.sandbound;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class HorusArtifactEvents {

    private HorusArtifactEvents() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof LivingEntity attacker) || attacker.level().isClientSide
                || Artifacts.stone(event.getEntity())
                || !(attacker.getMainHandItem().getItem() instanceof HorusAscensionItem)) {
            return;
        }

        if (!ArtifactStrike.matches(event, HorusAscensionItem.class, false)) return;

        LivingEntity target = event.getEntity();
        float yawRadians = attacker.getYRot() * ((float) Math.PI / 180.0F);
        target.setDeltaMovement(target.getDeltaMovement().add(
                -Mth.sin(yawRadians) * 0.5D, 0.1D, Mth.cos(yawRadians) * 0.5D));
    }

}
