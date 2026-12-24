package com.hp.sandbound;

import java.util.List;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;

class ArtifactArmor extends ArmorItem implements IArtifact {
    private static final ArmorMaterial RA = CaravanArmor.material("ra");
    private static final ArmorMaterial ATEM = CaravanArmor.material("atem");
    private final God god;

    ArtifactArmor(God god, Type type) {
        super(god == God.RA ? RA : ATEM, type, new Item.Properties().rarity(Rarity.RARE).durability(switch (type) {
            case HELMET -> 481;
            case CHESTPLATE -> 555;
            case LEGGINGS -> 592;
            default -> 407;
        }));
        this.god = god;
    }

    @Override
    public God getGod() {
        return god;
    }

    @Override
    public com.google.common.collect.Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        var base = super.getAttributeModifiers(slot, stack);
        if (slot != getEquipmentSlot()) return base;
        var result = com.google.common.collect.HashMultimap.create(base);
        if (getType() == Type.CHESTPLATE) result.put(Attributes.ARMOR_TOUGHNESS,
                new AttributeModifier(java.util.UUID.fromString("b7f04a0d-28d0-513f-b4f7-a2916e764237"), "atum.artifact_toughness", 3, AttributeModifier.Operation.ADDITION));
        if (getType() == Type.BOOTS) result.put(Attributes.MOVEMENT_SPEED,
                new AttributeModifier(java.util.UUID.fromString("6861222c-450e-5d42-9ff2-37d4a050235a"), "atum.artifact_speed", 0.02, AttributeModifier.Operation.ADDITION));
        return result;
    }

    static void tick(Player player) {
        if (player.level().isClientSide()) return;
        for (var slot : List.of(EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS)) {
            if (!(player.getItemBySlot(slot).getItem() instanceof ArtifactArmor armor) || armor.getGod() != God.RA) return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0, true, false));
    }

    static void reduceLeggingsKnockback(LivingKnockBackEvent event) {
        var entity = event.getEntity();
        if (entity.onGround() && entity.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ArtifactArmor) {
            event.setStrength(event.getStrength() * 0.5F);
        }
    }
    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new DivineArmorModels());
    }
}
