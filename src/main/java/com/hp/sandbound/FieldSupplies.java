package com.hp.sandbound;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.HitResult;

final class FieldSupplies {
    static final Map<String, Supplier<Item>> ITEMS = define();

    private static Map<String, Supplier<Item>> define() {
        var entries = new LinkedHashMap<String, Supplier<Item>>();
        for (String id : ("palm_stick deadwood_stick dusty_bone dusty_bone_stick cloth_scrap fertile_soil_pile "
                + "linen_thread linen_cloth flax emmer emmer_dough nebu_ingot nebu_drop khnumite "
                + "ectoplasm efreet_heart mandibles wolf_pelt glistering_date coin_gold").split(" ")) {
            entries.put(id, () -> new Item(new Item.Properties()));
        }
        for (String god : Masonry.GODS) entries.put(god + "_godshard", () -> new Item(new Item.Properties()));
        entries.put("papyrus_plant", () -> new ItemNameBlockItem(OasisBlocks.get("papyrus"), new Item.Properties()));
        entries.put("ophidian_tongue_flower", () -> new Item(new Item.Properties()));
        entries.put("anputs_fingers_spores", () -> new ItemNameBlockItem(OasisBlocks.get("anputs_fingers"), new Item.Properties()));
        for (String animal : java.util.List.of("desert_wolf", "camel")) {
            for (String metal : java.util.List.of("iron", "gold", "diamond")) {
                entries.put(animal + "_" + metal + "_armor", () -> new MountArmor(animal.equals("camel"), switch (metal) {
                    case "iron" -> 5;
                    case "gold" -> 7;
                    default -> 11;
                }));
            }
        }
        entries.put("idol_of_labor", () -> new Item(new Item.Properties().rarity(Rarity.RARE)) {
            @Override
            public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                if (!level.isClientSide()) player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "item.atum.idol_of_labor." + (1 + level.getRandom().nextInt(65))).withStyle(net.minecraft.ChatFormatting.GOLD), true);
                return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
            }
        });
        Relics.define(entries);
        CaravanArmor.define(entries);
        
        for (String god : Masonry.GODS) entries.put("scepter_" + god, () -> new SwordItem(NebuArtifactTier.INSTANCE, 3, -2.4F, new Item.Properties()));
        entries.put("quail_egg", QuailEggEntity.Egg::new);
        Artifacts.define(entries);
        entries.put("iron_scimitar", () -> new SwordItem(Tiers.IRON, 3, -2.4F, new Item.Properties()));
        CaravanWeapons.define(entries);
        entries.put("short_bow", () -> new BowItem(new Item.Properties().durability(384)));
        entries.put("brigand_shield", () -> new DesertShield(new Item.Properties().durability(150)));
        entries.put("flax_seeds", () -> new ItemNameBlockItem(OasisBlocks.get("flax_block"), new Item.Properties()));
        entries.put("emmer_seeds", () -> new ItemNameBlockItem(OasisBlocks.get("emmer_wheat"), new Item.Properties()));
        entries.put("emmer_flour", Flour::new);
        entries.put("emmer_bread", () -> food(4, 0.9F));
        entries.put("camel", () -> food(3, 0.2F));
        entries.put("camel_cooked", () -> food(9, 0.7F));
        entries.put("quail", () -> food(1, 0.4F));
        entries.put("quail_cooked", () -> food(5, 0.8F));
        entries.put("date", () -> new Item(new Item.Properties().food(Foods.APPLE)));
        entries.put("golden_date", () -> goldenDate(false));
        entries.put("golden_date_enchanted", () -> goldenDate(true));
        entries.put("crunchy_scarab", () -> scarab(3, 0.1F));
        entries.put("crunchy_golden_scarab", () -> scarab(6, 1.3F));
        entries.put("limestone_sword", () -> new SwordItem(Tiers.STONE, 3, -2.4F, new Item.Properties()));
        entries.put("limestone_pickaxe", () -> new PickaxeItem(Tiers.STONE, 1, -2.8F, new Item.Properties()));
        entries.put("limestone_shovel", () -> new ShovelItem(Tiers.STONE, 1.5F, -3.0F, new Item.Properties()));
        entries.put("limestone_axe", () -> new AxeItem(Tiers.STONE, 7, -3.2F, new Item.Properties()));
        entries.put("limestone_hoe", () -> new HoeItem(Tiers.STONE, -1, -2.0F, new Item.Properties()));
        return Collections.unmodifiableMap(entries);
    }

    private static Item food(int nutrition, float saturation) {
        return new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).build()));
    }

    private static Item scarab(int nutrition, float saturation) {
        return new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).build())) {
            @Override
            public int getUseDuration(ItemStack stack) {
                return 10;
            }
        };
    }

    private static Item goldenDate(boolean enchanted) {
        var food = new FoodProperties.Builder().nutrition(5).saturationMod(1.5F).alwaysEat()
                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, enchanted ? 400 : 100, 1), 1)
                .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 2400, enchanted ? 3 : 0), 1);
        if (enchanted) {
            food.effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000), 1);
        }
        return new Item(new Item.Properties().food(food.build()).rarity(enchanted ? Rarity.EPIC : Rarity.RARE)) {
            @Override
            public boolean isFoil(ItemStack stack) {
                return enchanted || super.isFoil(stack);
            }
        };
    }

    private static final class Flour extends Item {
        Flour() {
            super(new Properties());
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            var pos = hit.getBlockPos();
            if (hit.getType() != HitResult.Type.BLOCK || !level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, hit.getDirection(), stack)) return InteractionResultHolder.pass(stack);
            var state = level.getBlockState(pos);
            boolean cauldron = state.is(Blocks.WATER_CAULDRON);
            if (!cauldron && !(state.is(Blocks.WATER) && state.getFluidState().isSource())) return InteractionResultHolder.pass(stack);
            if (!level.isClientSide()) {
                if (cauldron) LayeredCauldronBlock.lowerFillLevel(state, level, pos);
                else if (!level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) return InteractionResultHolder.fail(stack);
                var dough = new ItemStack(BuiltInRegistries.ITEM.get(OasisBlocks.key("emmer_dough")));
                stack = ItemUtils.createFilledResult(stack, player, dough);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }
}
