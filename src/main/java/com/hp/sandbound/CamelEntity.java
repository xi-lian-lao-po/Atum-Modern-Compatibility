package com.hp.sandbound;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class CamelEntity extends net.minecraft.world.entity.animal.horse.AbstractChestedHorse implements RangedAttackMob {
    private boolean didSpit;
    private static final EntityDataAccessor<Integer> PACK = SynchedEntityData.defineId(CamelEntity.class, EntityDataSerializers.INT);
    final SimpleContainer cargo = new SimpleContainer(27);
    private CamelEntity ahead;
    private CamelEntity behind;

    private void syncPack() {
        if (level().isClientSide) return;
        var rug = CamelGear.carpet(cargo.getItem(0));
        int flags = rug == null ? 0 : rug.getId()+1;
        if (!cargo.getItem(1).isEmpty()) flags |= 32;
        if (!cargo.getItem(2).isEmpty()) flags |= 64;
        entityData.set(PACK, flags);
    }

    int rug() { return (entityData.get(PACK) & 31)-1; }
    boolean packed(boolean left) { return hasChest() || (entityData.get(PACK) & (left ? 32 : 64)) != 0; }

    @Override public SlotAccess getSlot(int slot) {
        if (slot == 499 && !hasChest()) return SlotAccess.NULL;
        return super.getSlot(slot);
    }

    @Override public void openCustomInventoryScreen(Player player) {
        if (hasChest()) {
            super.openCustomInventoryScreen(player);
            return;
        }
        if (!level().isClientSide && isTamed() && !isBaby() && (!isVehicle() || hasPassenger(player)))
            player.openMenu(new SimpleMenuProvider((id,bag,user)->new CamelGear(id,bag,this),getDisplayName()));
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!isVehicle() && !isBaby() && !hasChest() && !player.isSecondaryUseActive()) {
            if (stack.is(Items.CHEST)) return InteractionResult.PASS;
            if (isTamed()) {
                for (int i=0; i<3; i++) {
                    if (!cargo.getItem(i).isEmpty() || !CamelGear.valid(i+2,stack)) continue;
                    if (!level().isClientSide) {
                        cargo.setItem(i,stack.copyWithCount(1));
                        if (!player.isCreative()) stack.shrink(1);
                    }
                    return InteractionResult.sidedSuccess(level().isClientSide);
                }
            }
        }
        return super.mobInteract(player,hand);
    }

    @Override protected void dropEquipment() {
        super.dropEquipment();
        for (var stack:cargo.removeAllItems()) {
            if (!EnchantmentHelper.hasVanishingCurse(stack)) spawnAtLocation(stack);
        }
    }

    @Override public boolean tameWithName(Player owner) {
        boolean wild = !isTamed();
        if (!super.tameWithName(owner)) return false;
        if (wild && getAttribute(Attributes.MAX_HEALTH).getBaseValue()==20) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
            heal(20);
        }
        return true;
    }
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> COAT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(CamelEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COAT,0);
        entityData.define(PACK,0);
    }

    int coat() { return entityData.get(COAT); }

    @Override public void tick() {
        super.tick();
        // 旧村庄模板使用负数表示尚未选色，需要等实体放到实际群系后再选择。
        if (!level().isClientSide && coat()<0) chooseCoat(random);
    }

    @Override protected void randomizeAttributes(net.minecraft.util.RandomSource rng) {
        chooseCoat(rng);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(isTamed() ? 40 : 20);
        setHealth(getMaxHealth());
    }

    private void chooseCoat(net.minecraft.util.RandomSource rng) {
        var biome = level().getBiome(blockPosition()).unwrapKey().map(key -> key.location().toString()).orElse("");
        boolean common = rng.nextInt(100) <= 50;
        entityData.set(COAT, switch (biome) {
            case "atum:sand_plains" -> common ? 0 : 5;
            case "atum:sand_dunes" -> common ? 0 : 2;
            case "atum:oasis" -> common ? 0 : 1;
            case "atum:dead_oasis" -> common ? 3 : 4;
            default -> rng.nextInt(6);
        });
    }

    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AtumCoat",coat());
        var slots = net.minecraft.core.NonNullList.withSize(cargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); i++) slots.set(i, cargo.getItem(i));
        tag.put("AtumCargo",ContainerHelper.saveAllItems(new net.minecraft.nbt.CompoundTag(),slots));
    }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(COAT,net.minecraft.util.Mth.clamp(tag.getInt("AtumCoat"),-1,5));
        cargo.clearContent();
        var slots = net.minecraft.core.NonNullList.withSize(cargo.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("AtumCargo"),slots);
        for (int i = 0; i < slots.size(); i++) cargo.setItem(i, slots.get(i));
        if (CamelGear.carpet(getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)) != null && cargo.getItem(0).isEmpty()) {
            cargo.setItem(0,getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
            MountArmor.equip(this, ItemStack.EMPTY);
        }
        MountArmor.equip(this, getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
        syncPack();
    }

    SimpleContainer saddleInventory() {
        return inventory;
    }
    @Override public boolean canMate(net.minecraft.world.entity.animal.Animal partner) {
        return partner instanceof CamelEntity camel && camel != this && canParent() && camel.canParent();
    }
    @Override public boolean isFood(net.minecraft.world.item.ItemStack stack) {
        return stack.is(DesertFauna.item("date")) || stack.is(DesertFauna.item("golden_date")) || stack.is(DesertFauna.item("emmer")) || super.isFood(stack);
    }
    @Override protected boolean handleEating(Player player, net.minecraft.world.item.ItemStack stack) {
        if (stack.is(DesertFauna.item("emmer"))) return super.handleEating(player,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT));
        if (stack.is(DesertFauna.item("date")) || stack.is(DesertFauna.item("golden_date"))) {
            return super.handleEating(player,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_CARROT));
        }
        return super.handleEating(player,stack);
    }

    public CamelEntity(EntityType<? extends CamelEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 3;
        setMaxUpStep(1.6F);
        cargo.addListener(changed -> syncPack());
        this.setCanPickUpLoot(false);
        AttributeInstance jumpStrength = this.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpStrength != null) {
            jumpStrength.setBaseValue(0.0D);
        }
    }

    @Override
    protected void registerGoals() {
        var plan = FaunaGoals.start(this, 0);
        plan.act(1, new RunAroundLikeCrazyGoal(this, 1.2));
        plan.act(2, new Caravan());
        plan.act(3, new RangedAttackGoal(this, 1.25, 40, 20), new PanicGoal(this, 1.2));
        plan.act(4, new BreedGoal(this, 1));
        plan.act(5, new FollowParentGoal(this, 1));
        plan.wander(6, 0.7);
        plan.observe(7, 8, 6);

        plan.target(1, new SpitTargetGoal(this));
        plan.target(2, new DefendWolfGoal<>(this, DesertWolfEntity.class));
        plan.target(3, new DefendWolfGoal<>(this, Wolf.class));
    }

    @Override
    public CamelEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        CamelEntity calf = new CamelEntity(DesertFauna.CAMEL.get(), level);
        int inherited = partner instanceof CamelEntity camel && random.nextBoolean() ? camel.coat() : coat();
        calf.entityData.set(COAT, inherited);
        calf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        calf.setHealth(calf.getMaxHealth());
        return calf;
    }

    private final class Caravan extends Goal {
        private CamelEntity candidate;
        private double speed;
        private int grace;
        Caravan() { setFlags(java.util.EnumSet.of(Flag.MOVE)); }

        private boolean anchored(CamelEntity lead) {
            for (int n=0; n<8 && lead!=null && lead!=CamelEntity.this && lead.isAlive(); n++,lead=lead.ahead)
                if (lead.isLeashed()) return true;
            return false;
        }

        @Override public boolean canUse() {
            if (isLeashed() || isVehicle() || ahead!=null) return false;
            candidate=null;
            double best=Double.MAX_VALUE;
            for (var other:level().getEntitiesOfClass(CamelEntity.class,getBoundingBox().inflate(9,4,9))) {
                if (other.behind!=null || !anchored(other)) continue;
                double distance=distanceToSqr(other);
                if (distance>=4 && distance<best) { best=distance; candidate=other; }
            }
            return candidate!=null;
        }

        @Override public void start() {
            ahead=candidate;
            ahead.behind=CamelEntity.this;
            speed=2.1;
            grace=0;
        }

        @Override public boolean canContinueToUse() {
            if (isLeashed() || isVehicle() || !anchored(ahead) || ahead.behind!=CamelEntity.this) return false;
            if (distanceToSqr(ahead)>676) {
                if (speed<=3) { speed*=1.2; grace=reducedTickDelay(40); }
                else if (--grace<=0) return false;
            }
            return true;
        }

        @Override public void tick() {
            if (ahead==null) return;
            var delta=ahead.position().subtract(position());
            var target=ahead.position().subtract(delta.normalize().scale(Math.min(2,delta.length())));
            getNavigation().moveTo(target.x,target.y,target.z,speed);
        }

        @Override public void stop() {
            if (ahead!=null && ahead.behind==CamelEntity.this) ahead.behind=null;
            ahead=null;
            candidate=null;
            getNavigation().stop();
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        CamelSpitEntity spit = new CamelSpitEntity(DesertFauna.CAMEL_SPIT.get(), this.level());
        spit.setOwner(this);
        double offset = (this.getBbWidth() + 1.0F) * 0.5D;
        float bodyRotation = this.yBodyRot * ((float) Math.PI / 180.0F);
        spit.setPos(
                this.getX() - offset * Mth.sin(bodyRotation),
                this.getEyeY() - 0.1D,
                this.getZ() + offset * Mth.cos(bodyRotation));
        double x = target.getX() - this.getX();
        double y = target.getY(0.3333333333333333D) - spit.getY();
        double z = target.getZ() - this.getZ();
        float arc = (float) Math.sqrt(x * x + z * z) * 0.2F;
        spit.shoot(x, y + arc, z, 1.5F, 10.0F);
        if (!this.isSilent()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.LLAMA_SPIT, this.getSoundSource(), 1.0F,
                    1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F);
        }
        this.level().addFreshEntity(spit);
        this.didSpit = true;
    }

    private static final class SpitTargetGoal extends HurtByTargetGoal {
        private final CamelEntity camel;

        private SpitTargetGoal(CamelEntity camel) {
            super(camel);
            this.camel = camel;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.camel.didSpit) {
                this.camel.didSpit = false;
                return false;
            }
            return super.canContinueToUse();
        }
    }

    private static final class DefendWolfGoal<T extends Wolf> extends NearestAttackableTargetGoal<T> {
        private DefendWolfGoal(CamelEntity camel, Class<T> targetClass) {
            super(camel, targetClass, 16, false, true,
                    target -> target instanceof Wolf wolf && !wolf.isTame());
        }

        @Override
        protected double getFollowDistance() {
            return super.getFollowDistance() * 0.25D;
        }
    }
}
