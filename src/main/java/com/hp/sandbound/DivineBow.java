package com.hp.sandbound;

import java.util.Map;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.entity.player.Player;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

final class DivineBow extends BowItem implements IArtifact {
    private final God god;
    private final String arrow;

    private DivineBow(God god, String arrow) {
        super(new Properties().rarity(Rarity.RARE).durability(650));
        this.god = god;
        this.arrow = arrow;
    }

    static void define(Map<String, Supplier<Item>> entries) {
        entries.put("anputs_grounding", () -> new DivineBow(God.ANPUT, "slowness"));
        entries.put("horus_soaring", () -> new DivineBow(God.HORUS, "straight"));
        entries.put("isis_division", () -> new DivineBow(God.ISIS, "double"));
        entries.put("montus_blast", () -> new DivineBow(God.MONTU, "explosive"));
        entries.put("ras_fury", () -> new DivineBow(God.RA, "fire"));
        entries.put("seths_venom", () -> new DivineBow(God.SETH, "poison"));
        entries.put("shus_breath", () -> new DivineBow(God.SHU, "quickdraw"));
        entries.put("tefnuts_rain", () -> new DivineBow(God.TEFNUT, "rain"));
    }

    @Override
    public God getGod() {
        return god;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(Artifacts.nebu());
    }

    int chargeMultiplier() {
        return god == God.SHU ? 2 : 1;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player)) return;
        var ammo = player.getProjectile(stack);
        boolean creative = player.getAbilities().instabuild;
        boolean free = creative || stack.getEnchantmentLevel(Enchantments.INFINITY_ARROWS) > 0;
        int ticks = net.minecraftforge.event.ForgeEventFactory.onArrowLoose(stack, level, player,
                (getUseDuration(stack) - remaining) * chargeMultiplier(), !ammo.isEmpty() || free);
        if (ticks < 0 || ammo.isEmpty() && !free) return;
        float charge = getPowerForTime(ticks);
        if (charge < 0.1F) return;
        if (ammo.isEmpty()) ammo = new ItemStack(Items.ARROW);
        boolean infinite = creative || ammo.getItem() instanceof ArrowItem type && type.isInfinite(ammo, stack, player);
        if (!level.isClientSide) {
            var shot = new DivineArrow(arrow, player, ammo, charge == 1F);
            int power = stack.getEnchantmentLevel(Enchantments.POWER_ARROWS);
            if (power > 0) shot.setBaseDamage(shot.getBaseDamage() + 0.5 * (power + 1));
            shot.setKnockback(stack.getEnchantmentLevel(Enchantments.PUNCH_ARROWS));
            if (stack.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0) shot.setSecondsOnFire(100);
            if (infinite) shot.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            float speed = charge * (god == God.TEFNUT ? 2.5F : 3F);
            shot.shootFromRotation(user, user.getXRot(), user.getYRot(), 0, speed, 1);
            if (!level.addFreshEntity(shot)) return;
            if (god == God.ISIS) {
                var extra = shot.extra(user);
                extra.shootFromRotation(user, user.getXRot(), user.getYRot(), 0, speed, 1);
                level.addFreshEntity(extra);
            }
            stack.hurtAndBreak(1, player, owner -> owner.broadcastBreakEvent(owner.getUsedItemHand()));
            if (!infinite) {
                ammo.shrink(1);
                if (ammo.isEmpty()) player.getInventory().removeItem(ammo);
            }
        }
        level.playSound(null, player, net.minecraft.sounds.SoundEvents.ARROW_SHOOT, net.minecraft.sounds.SoundSource.PLAYERS,
                1, 1F / (level.random.nextFloat() * 0.4F + 1.2F) + charge * 0.5F);
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
    }
}
