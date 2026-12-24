package com.hp.sandbound;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class AnubisWrathItem extends SwordItem implements IArtifact {

    private static final String SOULS_TAG = "souls";

    public AnubisWrathItem() {
        super(NebuArtifactTier.INSTANCE, 1, -2.4F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.ANUBIS;
    }

    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute, net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot, ItemStack stack) {
        if (slot != net.minecraft.world.entity.EquipmentSlot.MAINHAND) return super.getAttributeModifiers(slot, stack);
        int tier = getTier(stack);
        double attackDamage = tier == 3 ? 9.0D : tier + 5.0D;
        double attackSpeed = switch (tier) {
            case 0 -> -2.4D;
            case 1 -> -2.3D;
            case 2 -> -2.2D;
            default -> -2.0D;
        };

        return com.google.common.collect.ImmutableMultimap.of(
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, new net.minecraft.world.entity.ai.attributes.AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", attackDamage, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION),
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED, new net.minecraft.world.entity.ai.attributes.AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", attackSpeed, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!ArtifactStrike.matches(event, AnubisWrathItem.class, true)) return;
        var target = event.getEntity();
        var player = (Player) event.getSource().getDirectEntity();
        if (getTier(player.getMainHandItem()) == 3
                && target.getMobType() != net.minecraft.world.entity.MobType.UNDEAD && !Artifacts.stone(target)) {
            event.setAmount(event.getAmount() * 2.0F);
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }

        Entity source = event.getSource().getEntity();
        if (source instanceof LivingEntity living
                && living.getMainHandItem().getItem() instanceof AnubisWrathItem) {
            ItemStack stack = living.getMainHandItem();
            int souls = getSouls(stack) + 1;
            stack.getOrCreateTag().putInt(SOULS_TAG, souls);
            if (souls == 50 || souls == 150 || souls == 500) {

                source.level().playSound(null, source.blockPosition(), SoundEvents.ITEM_PICKUP,
                        SoundSource.PLAYERS, 1.0F, 0.0F);
                if (living instanceof Player player) {
                    player.displayClientMessage(Component.translatable("atum.anubis_wrath.levelup"), true);
                }
            }
        }

        if (event.getEntity() instanceof Player player) {
            ItemStack stack = findAnubisWrath(player);
            if (!stack.isEmpty()) {
                stack.getOrCreateTag().putInt(SOULS_TAG, getSouls(stack) / 2);

                player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    public static int getSouls(ItemStack stack) {
        return Artifacts.data(stack).getInt(SOULS_TAG);
    }

    public static int getTier(ItemStack stack) {
        int souls = getSouls(stack);
        if (souls < 50) {
            return 0;
        }
        if (souls < 150) {
            return 1;
        }
        if (souls < 500) {
            return 2;
        }
        return 3;
    }

    private static ItemStack findAnubisWrath(Player player) {
        if (player.getOffhandItem().getItem() instanceof AnubisWrathItem) {
            return player.getOffhandItem();
        }
        if (player.getMainHandItem().getItem() instanceof AnubisWrathItem) {
            return player.getMainHandItem();
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof AnubisWrathItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
