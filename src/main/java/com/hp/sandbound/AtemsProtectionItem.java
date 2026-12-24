package com.hp.sandbound;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class AtemsProtectionItem extends ShieldItem implements IArtifact {

    private static final String IMMUNITY = "atum_modern_compat:atem_immunity";
    private static final Set<Player> BLOCKING_PLAYERS = Collections.newSetFromMap(new WeakHashMap<>());

    public AtemsProtectionItem() {
        super(new Item.Properties().durability(600).rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.ATEM;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) BLOCKING_PLAYERS.add(player);
        return super.use(level, player, hand);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Artifacts.nebu());
    }

    public static void updateBlockingState(Player player) {
        if (player.level().isClientSide) return;
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof AtemsProtectionItem) {
            BLOCKING_PLAYERS.add(player);
        } else {
            BLOCKING_PLAYERS.remove(player);
        }
    }

    public static void tickImmunity(Player player) {
        var data = player.getPersistentData();
        int remaining = data.getInt(IMMUNITY);
        if (remaining > 1) data.putInt(IMMUNITY, remaining - 1);
        else if (remaining == 1) data.remove(IMMUNITY);
    }

    public static void handleLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        var data = player.getPersistentData();
        if (event.getSource().getEntity() instanceof LivingEntity && BLOCKING_PLAYERS.remove(player)
                && player.isUsingItem() && player.getUseItem().getItem() instanceof AtemsProtectionItem
                && player.getRandom().nextDouble() <= 0.2D) {
            data.putInt(IMMUNITY, 200);
        }
        if (data.getInt(IMMUNITY) > 0) event.setAmount(0.0F);
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(EquipmentRenderer.itemRenderer());
    }
}
