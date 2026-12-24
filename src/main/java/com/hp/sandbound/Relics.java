package com.hp.sandbound;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class Relics {
    private static final List<String> GRADES = List.of("silver", "gold", "sapphire", "ruby", "emerald", "diamond");
    private static final int[] CUMULATIVE = {48, 73, 93, 108, 118, 123};

    static void define(Map<String, Supplier<Item>> entries) {
        for (String type : List.of("ring", "brooch", "necklace", "bracelet", "idol")) {
            entries.put("relic_dirty_" + type, () -> new Dirty(type));
            for (String grade : GRADES) {
                entries.put("relic_" + grade + "_" + type, () -> new Item(new Item.Properties().stacksTo(16)));
            }
        }
        entries.put("coin_dirty", () -> new Dirty("coin"));
        entries.put("linen_bandage", Bandage::new);
        entries.put("nebu_hammer", Hammer::new);
        entries.put("scroll", () -> new Item(new Item.Properties()));
        for (String type : List.of("forsaken", "mummified", "jeweled", "skeletal")) {
            entries.put("fish_" + type, () -> new Item(new Item.Properties()));
        }
    }

    private static final class Dirty extends Item {
        private final String shape;

        Dirty(String shape) {
            super(new Properties());
            this.shape = shape;
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            var level = entity.level();
            if (level.isClientSide() || stack.isEmpty()) return false;
            var state = level.getBlockState(entity.blockPosition());
            if (!state.getFluidState().is(FluidTags.WATER) && !state.is(Blocks.WATER_CAULDRON)) return false;
            var random = level.getRandom();
            boolean coin = shape.equals("coin");
            int[] results = new int[GRADES.size()];
            int failures = 0;
            // 逐件掷骰，再按品质合并掉落，避免把整组遗物一次拆成几十个实体。
            for (int i = 0; i < stack.getCount(); i++) {
                int grade = 0;
                if (!coin) {
                    int roll = random.nextInt(123);
                    while (roll >= CUMULATIVE[grade]) grade++;
                }
                if (random.nextFloat() <= 0.1F) failures++;
                else results[grade]++;
            }
            boolean success = false;
            for (int grade = 0; grade < results.length; grade++) {
                if (results[grade] == 0) continue;
                String id = coin ? "coin_gold" : "relic_" + GRADES.get(grade) + "_" + shape;
                var output = new ItemStack(BuiltInRegistries.ITEM.get(OasisBlocks.key(id)), results[grade]);
                while (!output.isEmpty()) {
                    var drop = new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), output.split(output.getMaxStackSize()));
                    if (level.addFreshEntity(drop)) success = true;
                    else failures += drop.getItem().getCount();
                }
            }
            if (success) level.playSound(null, entity.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, entity.getSoundSource(), 0.8F, 0.8F + random.nextFloat() * 0.4F);
            if (failures > 0) level.playSound(null, entity.blockPosition(), SoundEvents.ITEM_BREAK, entity.getSoundSource(), 0.8F, 0.8F + random.nextFloat() * 0.4F);
            entity.discard();
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("atum.tooltip.dirty").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("atum.tooltip.dirty.description").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static final class Bandage extends Item {
        Bandage() {
            super(new Properties());
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.BOW;
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return 75;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            if (!level.isClientSide() && user instanceof Player player) {
                player.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                        .filter(effect -> !effect.isBeneficial()).toList().forEach(player::removeEffect);
                player.heal(10);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return stack;
        }
    }

    private static final class Hammer extends Item {
        Hammer() {
            super(new Properties());
        }

        @Override
        public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            return key.getNamespace().equals("atum") && key.getPath().endsWith("godforged_block");
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return isCorrectToolForDrops(stack, state) ? 50 : super.getDestroySpeed(stack, state);
        }
    }
}
