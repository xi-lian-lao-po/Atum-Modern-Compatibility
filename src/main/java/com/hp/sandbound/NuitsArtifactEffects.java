package com.hp.sandbound;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

final class NuitsArtifactEffects {

    static void apply(LivingEntity target, LivingEntity attacker, MobEffect effect, boolean empowered) {
        if (target == attacker || target.level().isClientSide) {
            return;
        }

        target.addEffect(new MobEffectInstance(effect, 60, empowered ? 2 : 1));
    }

    private NuitsArtifactEffects() {
    }
}
