package com.hp.sandbound;

import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Sandbound.MOD_ID)
public final class ArtifactStrike {
    // 同一玩家只保留本次蓄满的攻击。受伤事件和武器命中回调必须对应同一目标和主手物品。
    private record Hit(int tick, int target, ItemStack weapon) {}
    private static final Map<Player, Hit> PENDING = new WeakHashMap<>();

    private ArtifactStrike() {}

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void begin(AttackEntityEvent event) {
        var player = event.getEntity();
        if (player.level().isClientSide) return;
        if (PENDING.remove(player) != null) {
            LogUtils.getLogger().debug("Discarded unfinished artifact strike for {}", player.getUUID());
        }
        if (event.isCanceled() || !(event.getTarget() instanceof LivingEntity target)) return;
        var stack = player.getMainHandItem();
        var weapon = stack.getItem();
        if (!(weapon instanceof HammerItem || weapon instanceof HorusAscensionItem
                || weapon instanceof AnubisWrathItem || weapon instanceof NepthysBanishingItem
                || weapon instanceof SethsStingItem || weapon instanceof MontusStrikeItem)) return;
        if (player.getAttackStrengthScale(0.5F) == 1.0F) {
            PENDING.put(player, new Hit(player.tickCount, target.getId(), stack));
        }
    }

    static boolean matches(LivingHurtEvent event, Class<?> type, boolean consume) {
        if (!(event.getSource().getDirectEntity() instanceof Player player)
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !type.isInstance(player.getMainHandItem().getItem())) return false;
        return matches(player, event.getEntity(), consume);
    }

    static boolean matches(LivingEntity attacker, LivingEntity target, boolean consume) {
        if (!(attacker instanceof Player player) || player.level().isClientSide) return false;
        var hit = PENDING.get(player);
        if (hit == null || hit.tick() != player.tickCount || hit.target() != target.getId()
                || hit.weapon() != player.getMainHandItem()) return false;
        if (consume) PENDING.remove(player);
        return true;
    }
}
