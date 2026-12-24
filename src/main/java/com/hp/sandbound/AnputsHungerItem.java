package com.hp.sandbound;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Map;
import java.util.WeakHashMap;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class AnputsHungerItem extends DaggerItem implements IArtifact {

    private static final Map<Player, Appetite> APPETITES = new WeakHashMap<>();

    // 只累计主手持有期间的有效更新。归零后的下一次更新才扣饱食度。
    private static final class Appetite {
        private static final int NORMAL = 80;
        private static final int AFTER_HIT = 200;
        private int remaining = NORMAL;

        void advance(Player holder) {
            var food = holder.getFoodData();
            if (remaining == 0) {
                food.eat(-1, 0);
                remaining = NORMAL;
            } else if (food.getFoodLevel() > 0) {
                remaining--;
            }
        }

        void feed(Player holder, LivingEntity victim) {
            holder.getFoodData().eat(1, 0);
            victim.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40));
            remaining = AFTER_HIT;
        }
    }

    private static Appetite appetite(Player player) {
        return APPETITES.computeIfAbsent(player, ignored -> new Appetite());
    }

    public AnputsHungerItem() {
        super(new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.ANPUT;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)
                || !selected || player.getMainHandItem() != stack) {
            return;
        }

        appetite(player).advance(player);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player wielder = event.getEntity();
        if (wielder.level().isClientSide || !(event.getTarget() instanceof LivingEntity victim)) return;
        if (wielder.getMainHandItem().getItem() instanceof AnputsHungerItem) {
            appetite(wielder).feed(wielder, victim);
        }
    }
}
