package com.hp.sandbound;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public final class NebuArtifactTier implements Tier {

    public static final NebuArtifactTier INSTANCE = new NebuArtifactTier();

    private NebuArtifactTier() {
    }

    @Override
    public int getUses() {
        return 2250;
    }

    @Override
    public float getSpeed() {
        return 9.0F;
    }

    @Override
    public float getAttackDamageBonus() {
        return 4.0F;
    }

    @Override
    public int getLevel() { return net.minecraft.world.item.Tiers.NETHERITE.getLevel(); }

    @Override
    public int getEnchantmentValue() {
        return 22;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(Artifacts.nebu());
    }
}
