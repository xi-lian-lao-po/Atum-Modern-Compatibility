package com.hp.sandbound;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.DeferredRegister;

final class DivineArrow extends AbstractArrow {
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "atum");
    static final Map<String, Supplier<EntityType<DivineArrow>>> ARROWS = new LinkedHashMap<>();
    static {
        for (String kind : List.of("slowness", "straight", "double", "explosive", "fire", "poison", "quickdraw", "rain")) {
            String name = "arrow_" + kind;
            ARROWS.put(kind, TYPES.register(name, () -> EntityType.Builder.<DivineArrow>of(
                    (type, level) -> new DivineArrow(type, level, kind), MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(2).build("atum:" + name)));
        }
    }

    private final String kind;
    private boolean split;
    private boolean charged;
    private int flight;
    private ItemStack pickupStack = new ItemStack(Items.ARROW);

    private DivineArrow(EntityType<DivineArrow> type, Level level, String kind) {
        super(type, level);
        this.kind = kind;
    }

    DivineArrow(String kind, LivingEntity owner, ItemStack ammo, boolean full) {
        super(ARROWS.get(kind).get(), owner, owner.level());
        pickupStack = ammo.copyWithCount(1);
        this.kind = kind;
        charged = full;
        setCritArrow(full);
        if (kind.equals("fire")) setSecondsOnFire(100);
        if (kind.equals("straight") && full) setNoGravity(true);
    }

    DivineArrow extra(LivingEntity user) {
        var child = new DivineArrow(kind, user, pickupStack, charged);
        child.pickup = Pickup.CREATIVE_ONLY;
        child.split = true;
        child.setBaseDamage(getBaseDamage());
        return child;
    }

    @Override
    protected ItemStack getPickupItem() {
        return pickupStack.copy();
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || inGround) return;
        flight++;
        if (level().isClientSide()) {
            var particle = switch (kind) {
                case "fire" -> ParticleTypes.FLAME;
                case "poison" -> ParticleTypes.HAPPY_VILLAGER;
                case "rain" -> ParticleTypes.SPLASH;
                case "explosive" -> ParticleTypes.SMOKE;
                default -> ParticleTypes.CRIT;
            };
            level().addParticle(particle, getX(), getY(), getZ(), 0, 0, 0);
            return;
        }
        if (kind.equals("straight") && flight >= 300 && isNoGravity()) setNoGravity(false);
        if (!kind.equals("rain")) return;
        if (split && flight >= 150) discard();
        if (!charged || split || flight != 12 || !(getOwner() instanceof LivingEntity user)) return;
        var velocity = getDeltaMovement();
        for (var offset : List.of(Vec3.ZERO, new Vec3(0.5, 0, 0), new Vec3(-0.5, 0, 0), new Vec3(0, 0, 0.5), new Vec3(0, 0, -0.5))) {
            var small = extra(user);
            small.setPos(position().add(offset));
            small.setDeltaMovement(velocity.add(offset.scale(0.12)));
            small.setYRot(getYRot());
            small.setXRot(getXRot());
            if (offset == Vec3.ZERO) small.pickup = pickup;
            level().addFreshEntity(small);
        }
        discard();
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        var potion = PotionUtils.getMobEffects(pickupStack);
        potion.forEach(effect -> target.addEffect(new MobEffectInstance(effect.getEffect(),
                Math.max(1, effect.getDuration() / 8), effect.getAmplifier(), effect.isAmbient(), effect.isVisible()), getEffectSource()));
        if (pickupStack.is(Items.SPECTRAL_ARROW)) target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
        if (kind.equals("slowness") && (charged || random.nextFloat() <= 0.25F)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), getEffectSource());
        }
        if (kind.equals("poison")) target.addEffect(new MobEffectInstance(MobEffects.POISON, 80), getEffectSource());
        if (kind.equals("fire")) target.setSecondsOnFire(5);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (kind.equals("fire") && hit.getEntity() instanceof LivingEntity target && !target.fireImmune() && target.isOnFire()) {
            setBaseDamage(getBaseDamage() * 1.5);
        }
        super.onHitEntity(hit);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!kind.equals("fire") || !(level() instanceof ServerLevel level) || !DesertConfig.FIRE_BLOCKS.get()) return;
        var pos = hit.getBlockPos().relative(hit.getDirection());
        if (getOwner() instanceof Player player && !level.mayInteract(player, pos)) return;
        if (BaseFireBlock.canBePlacedAt(level, pos, hit.getDirection())) level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (charged && kind.equals("explosive") && level() instanceof ServerLevel level) {
            Vec3 hit = result.getLocation();
            level.explode(this, hit.x, hit.y, hit.z, 2, DesertConfig.EXPLOSION_BLOCKS.get()
                    ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE);
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Ammo",pickupStack.save(new CompoundTag()));
        tag.putBoolean("Charged", charged);
        tag.putBoolean("Split", split);
        tag.putInt("Flight", flight);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Ammo", 10)) pickupStack = ItemStack.of(tag.getCompound("Ammo"));
        charged = tag.getBoolean("Charged");
        split = tag.getBoolean("Split");
        flight = tag.getInt("Flight");
    }
}
