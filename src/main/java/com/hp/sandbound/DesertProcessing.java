package com.hp.sandbound;

import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;

@EventBusSubscriber(modid=Sandbound.MOD_ID)
final class DesertProcessing {
    @SubscribeEvent static void fuel(FurnaceFuelBurnTimeEvent event) {
        var id=BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if (!id.getNamespace().equals("atum")) return;
        if (id.getPath().equals("palm_stick") || id.getPath().equals("deadwood_stick")) {
            event.setBurnTime(100);
            return;
        }
        var kind=Masonry.BLOCKS.get(id.getPath());
        if (kind==null) return;
        switch (kind) {
            case LINEN -> event.setBurnTime(100);
            case CARPET -> event.setBurnTime(67);
            case SCAFFOLD -> event.setBurnTime(400);
            case LADDER -> {
                if (!id.getPath().equals("bone_ladder")) event.setBurnTime(300);
            }
        }
    }

    static void brew() {
        Map.of("dusty_bone",Potions.FIRE_RESISTANCE, "ectoplasm",Potions.INVISIBILITY,
                "glistering_date",Potions.REGENERATION, "khnumite",Potions.SLOWNESS,
                "mandibles",Potions.WEAKNESS, "fish_skeletal",Potions.WATER_BREATHING,
                "wolf_pelt",Potions.SWIFTNESS, "ophidian_tongue_flower",Potions.POISON)
                .forEach((item,potion)->BrewingRecipeRegistry.addRecipe(new Mix(Potions.AWKWARD, DesertFauna.item(item), potion)));
        BrewingRecipeRegistry.addRecipe(new Mix(Potions.WATER,DesertFauna.item("anputs_fingers_spores"),Potions.AWKWARD));
        BrewingRecipeRegistry.addRecipe(new Concentrate());
    }

    private record Mix(Potion from, net.minecraft.world.item.Item reagent, Potion to) implements IBrewingRecipe {
        public boolean isInput(ItemStack stack) {
            return stack.getItem() instanceof net.minecraft.world.item.PotionItem && PotionUtils.getPotion(stack) == from;
        }
        public boolean isIngredient(ItemStack stack) { return stack.is(reagent); }
        public ItemStack getOutput(ItemStack stack, ItemStack ingredient) {
            return isInput(stack) && isIngredient(ingredient)
                    ? PotionUtils.setPotion(new ItemStack(stack.getItem()), to) : ItemStack.EMPTY;
        }
    }

    // 肥沃土堆的七条强化配方只接受普通瓶，喷溅和滞留药水不参与这一步。
    private static final class Concentrate implements IBrewingRecipe {
        private final Map<Potion,Potion> upgrades=Map.of(
                Potions.LEAPING,Potions.STRONG_LEAPING,Potions.SWIFTNESS,Potions.STRONG_SWIFTNESS,
                Potions.HEALING,Potions.STRONG_HEALING,Potions.HARMING,Potions.STRONG_HARMING,
                Potions.POISON,Potions.STRONG_POISON,Potions.REGENERATION,Potions.STRONG_REGENERATION,
                Potions.STRENGTH,Potions.STRONG_STRENGTH);
        @Override public boolean isInput(ItemStack stack) {
            if (!stack.is(Items.POTION)) return false;
            var contents=PotionUtils.getPotion(stack);
            return PotionUtils.getCustomEffects(stack).isEmpty() && upgrades.containsKey(contents);
        }
        @Override public boolean isIngredient(ItemStack stack) {
            return stack.is(DesertFauna.item("fertile_soil_pile"));
        }
        @Override public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
            if (!isInput(input) || !isIngredient(ingredient)) return ItemStack.EMPTY;
            var potion=PotionUtils.getPotion(input);
            return PotionUtils.setPotion(new ItemStack(Items.POTION),upgrades.get(potion));
        }
    }
}
