package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public final class PtahsDecadenceItem extends PickaxeItem implements IArtifact {

    private static final ResourceLocation NEBU_INGOT_ID = new ResourceLocation("atum", "nebu_ingot");

    private static final Tier NEBU_TIER = new Tier() {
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

            return BuiltInRegistries.ITEM.getOptional(NEBU_INGOT_ID)
                    .map(item -> Ingredient.of(item))
                    .orElseGet(() -> Ingredient.of());
        }
    };

    public PtahsDecadenceItem() {
        super(NEBU_TIER, 1, -2.8F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.PTAH;
    }
}
