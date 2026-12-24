package com.hp.sandbound;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

public class AtemArmor extends ArtifactArmor {

    // 使用当前角色的存档，退出重进继续计时。死亡换角色时沿用原有重置行为。
    private static final String RECALL = "atum_modern_compat:atem_recall";

    public AtemArmor(Type type) {
        super(God.ATEM, type);
    }

    @Override
    public God getGod() {
        return God.ATEM;
    }

    public static boolean hasFullSet(Player player) {
        return isPiece(player.getItemBySlot(EquipmentSlot.HEAD), Type.HELMET)
                && isPiece(player.getItemBySlot(EquipmentSlot.CHEST), Type.CHESTPLATE)
                && isPiece(player.getItemBySlot(EquipmentSlot.LEGS), Type.LEGGINGS)
                && isPiece(player.getItemBySlot(EquipmentSlot.FEET), Type.BOOTS);
    }

    private static boolean isPiece(ItemStack stack, Type type) {
        return stack.getItem() instanceof AtemArmor armor && armor.getType() == type;
    }

    public static void tickRecallCooldown(ServerPlayer player) {
        var data = player.getPersistentData();
        int remaining = data.getInt(RECALL);
        if (remaining > 1) data.putInt(RECALL, remaining - 1);
        else if (remaining == 1) data.remove(RECALL);
    }

    public static void protectFromLethalDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getEntity().level().isClientSide()
                || event.getAmount() < player.getHealth()
                || !hasFullSet(player)
                || player.getPersistentData().getInt(RECALL) > 0) {
            return;
        }

        if (AtemsHomecomingItem.recall(player.level(), player) != null) {
            event.setAmount(0);
            player.setHealth(player.getMaxHealth());
            player.getPersistentData().putInt(RECALL, 24000);
            com.mojang.logging.LogUtils.getLogger().debug("Atem recall triggered for {}, cooldown=24000", player.getUUID());
        }
    }
}
