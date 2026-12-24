package com.hp.sandbound;

import java.util.function.Supplier;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class StormSpear extends TridentItem implements IArtifact {
    static final Supplier<EntityType<Flight>> TYPE = DivineArrow.TYPES.register("tefnuts_call", () ->
            EntityType.Builder.<Flight>of(Flight::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).updateInterval(2).build("atum:tefnuts_call"));

    StormSpear() {
        super(new Properties().rarity(Rarity.RARE).durability(650));
    }

    @Override public com.google.common.collect.Multimap<Attribute,AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        return com.google.common.collect.ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 3, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.6, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public God getGod() {
        return God.TEFNUT;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 7200;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Artifacts.nebu());
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player) || level.isClientSide()) return;
        int charge = getUseDuration(stack) - remaining;
        if (charge < 21 || stack.getDamageValue() >= stack.getMaxDamage() - 1) return;
        stack.hurtAndBreak(1, player, owner -> owner.broadcastBreakEvent(player.getUsedItemHand()));
        if (stack.isEmpty()) return;
        var thrown = new Flight(player, stack);
        thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, charge / 25F + 0.25F, 1);
        if (!level.addFreshEntity(thrown)) return;
        if (!player.getAbilities().instabuild) player.getInventory().removeItem(stack);
        level.playSound(null, thrown, SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1, 1);
    }

    static final class Flight extends ThrownTrident {
        private boolean returning;
        private ItemStack spear = ItemStack.EMPTY;
        @Override protected ItemStack getPickupItem() { return spear.copy(); }

        Flight(EntityType<Flight> type, Level level) {
            super(type, level);
        }

        Flight(Player player, ItemStack stack) {
            this(TYPE.get(), player.level());
            setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
            setOwner(player);
            spear = stack.copyWithCount(1);
            pickup = player.getAbilities().instabuild ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
            setBaseDamage(getBaseDamage() * 2);
        }

        @Override
        protected boolean canHitEntity(Entity entity) {
            return !returning && !ownedBy(entity) && super.canHitEntity(entity);
        }

        @Override
        protected void onHitEntity(EntityHitResult hit) {
            if (!(level() instanceof ServerLevel server) || returning) return;
            Entity target = hit.getEntity();
            var owner = getOwner();
            var source = damageSources().trident(this, owner == null ? this : owner);
            float damage = (float) Math.ceil(getDeltaMovement().length() * getBaseDamage());
            if (target instanceof LivingEntity living) damage += EnchantmentHelper.getDamageBonus(spear, living.getMobType());
            returning = true;
            if (target.hurt(source, damage)) {
                if (owner != null && target instanceof LivingEntity victim) EnchantmentHelper.doPostHurtEffects(victim, owner);
                if (owner instanceof LivingEntity attacker) EnchantmentHelper.doPostDamageEffects(attacker, target);
                if (server.canSeeSky(target.blockPosition())) {
                    var bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, server);
                    bolt.setPos(target.position());
                    bolt.setVisualOnly(!DesertConfig.LIGHTNING.get());
                    if (owner instanceof ServerPlayer player) bolt.setCause(player);
                    server.addFreshEntity(bolt);
                }
            }
            setDeltaMovement(getDeltaMovement().scale(-0.01));
            playSound(SoundEvents.TRIDENT_HIT, 4, 1);
        }

        @Override
        public void tick() {
            if (inGroundTime > 4) returning = true;
            if (returning && !level().isClientSide()) {
                var owner = getOwner();
                if (owner == null || !owner.isAlive() || owner.isSpectator()) {
                    if (pickup == Pickup.ALLOWED) spawnAtLocation(getPickupItem(), 0.1F);
                    discard();
                    return;
                }
                if (!isNoPhysics()) playSound(SoundEvents.TRIDENT_RETURN, 10, 1);
                setNoPhysics(true);
                Vec3 delta = owner.getEyePosition().subtract(position());
                setPosRaw(getX(), getY() + delta.y * 0.015, getZ());
                setDeltaMovement(getDeltaMovement().scale(0.95).add(delta.normalize().scale(0.05)));
            }
            super.tick();
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.put("Trident", spear.save(new CompoundTag()));
            tag.putBoolean("Returning", returning);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            spear = ItemStack.of(tag.getCompound("Trident"));
            returning = tag.getBoolean("Returning");
        }
    }
    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(EquipmentRenderer.itemRenderer());
    }
}
