package com.hp.sandbound;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

final class CaravanWeapons {
    private static final Map<Player, Integer> READY = new WeakHashMap<>();

    static final Tier KHNUMITE = new Tier() {
        public int getUses() { return 160; }
        public float getSpeed() { return 3.6F; }
        public float getAttackDamageBonus() { return 1.1F; }
        public int getEnchantmentValue() { return 10; }
        public int getLevel() { return net.minecraft.world.item.Tiers.STONE.getLevel(); }
        public Ingredient getRepairIngredient() { return Ingredient.of(BuiltInRegistries.ITEM.get(OasisBlocks.key("khnumite"))); }
    };

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            var player = event.getEntity();
            if (!player.level().isClientSide() && player.getMainHandItem().getItem() instanceof Blade
                    && player.getAttackStrengthScale(0.5F) == 1.0F) READY.put(player, player.tickCount);
        });
    }

    static void define(Map<String, Supplier<Item>> entries) {
        for (String name : java.util.List.of("iron", "stoneguard")) {
            var tier = name.equals("iron") ? Tiers.IRON : KHNUMITE;
            entries.put(name + "_greatsword", () -> new Blade(tier, 8, -3.2F, false));
            entries.put(name + "_khopesh", () -> new Blade(tier, 3, -2.6F, false));
            entries.put(name + "_club", () -> new Blade(tier, 13, -3.4F, true));
        }
        entries.put("stoneguard_sword", () -> new SwordItem(KHNUMITE, 3, -2.4F, new Item.Properties()));
        entries.put("iron_dagger", () -> new SwordItem(Tiers.IRON, 2, -2, new Item.Properties()));
        entries.put("dagger_poison", () -> new SwordItem(Tiers.IRON, 2, -2, new Item.Properties()) {
            @Override
            public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity user) {
                if (!user.level().isClientSide()) target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), user);
                return super.hurtEnemy(stack, target, user);
            }
        });
        entries.put("stoneguard_shield", () -> new DesertShield(new Item.Properties().durability(90)) {
            @Override
            public boolean isValidRepairItem(ItemStack item, ItemStack ingredient) {
                return ingredient.is(BuiltInRegistries.ITEM.get(OasisBlocks.key("khnumite")));
            }
        });
    }

    private static final class Blade extends SwordItem {
        private final boolean club;
        Blade(Tier tier, int damage, float speed, boolean club) {
            super(tier, damage, speed, new Properties());
            this.club = club;
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (attacker instanceof Player player && !player.level().isClientSide()
                    && Integer.valueOf(player.tickCount).equals(READY.remove(player))) {
                double yaw = Math.toRadians(player.getYRot());
                if (club) target.knockback(0.5, Math.sin(yaw), -Math.cos(yaw));
                else {
                    var area = target.getBoundingBox().inflate(1.25, 0.25, 1.25);
                    for (var other : player.level().getEntitiesOfClass(LivingEntity.class, area)) {
                        if (other == player || other == target || player.isAlliedTo(other) || player.distanceToSqr(other) >= 10) continue;
                        other.knockback(0.4, Math.sin(yaw), -Math.cos(yaw));
                        other.hurt(player.damageSources().playerAttack(player), 1);
                    }
                    player.sweepAttack();
                }
            }
            return super.hurtEnemy(stack, target, attacker);
        }
    }
}
