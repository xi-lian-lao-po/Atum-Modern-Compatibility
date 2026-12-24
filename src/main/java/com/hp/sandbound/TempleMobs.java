package com.hp.sandbound;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;

final class TempleMobs {
    private static List<String> prefixes=List.of(), suffixes=List.of();
    private static final String[] NUMBERS="I II III IV V VI VII VIII IX X XI XII XIII XIV XV".split(" ");

    static void names(byte[] english) {
        String stem="entity.atum.pharaoh.";
        var parts=com.google.gson.JsonParser.parseString(new String(english,java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject().keySet().stream().filter(key->key.startsWith(stem)).sorted().toList();
        prefixes=parts.stream().filter(key->Character.isUpperCase(key.charAt(stem.length()))).toList();
        suffixes=parts.stream().filter(key->Character.isLowerCase(key.charAt(stem.length()))).toList();
    }

    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "atum");
    static final Supplier<EntityType<Guardian>> GUARD = guardian("stoneguard", false, false);
    static final Supplier<EntityType<Guardian>> WARDEN = guardian("stonewarden", true, false);
    static final Supplier<EntityType<Guardian>> ALLY_GUARD = guardian("stoneguard_friendly", false, true);
    static final Supplier<EntityType<Guardian>> ALLY_WARDEN = guardian("stonewarden_friendly", true, true);
    static final Supplier<EntityType<Pharaoh>> PHARAOH = TYPES.register("pharaoh", () ->
            EntityType.Builder.of(Pharaoh::new, MobCategory.MONSTER).sized(0.75F, 2.4F).clientTrackingRange(12).build("atum:pharaoh"));
    static final Supplier<EntityType<PharaohOrb>> ORB = TYPES.register("pharaoh_orb", () ->
            EntityType.Builder.<PharaohOrb>of(PharaohOrb::new, MobCategory.MISC).sized(0.35F, 0.35F)
                    .clientTrackingRange(8).updateInterval(1).build("atum:pharaoh_orb"));

    private static Supplier<EntityType<Guardian>> guardian(String id, boolean large, boolean ally) {
        return TYPES.register(id, () -> EntityType.Builder.<Guardian>of(Guardian::new, ally ? MobCategory.CREATURE : MobCategory.MONSTER)
                .sized(large ? 1.35F : 0.65F, large ? 2.7F : 1.95F).fireImmune().clientTrackingRange(9).build("atum:" + id));
    }

    static void register(IEventBus bus, DeferredRegister<net.minecraft.world.item.Item> items) {
        TYPES.register(bus);
        DesertMobs.egg(items, "stoneguard", GUARD, 0xa39270, 0x4a524b);
        DesertMobs.egg(items, "stonewarden", WARDEN, 0x8f7e64, 0x1e6a66);
        DesertMobs.egg(items, "pharaoh", PHARAOH, 0xcdac54, 0x164564);
        bus.addListener((EntityAttributeCreationEvent event) -> {
            for (var kind : List.of(GUARD, WARDEN, ALLY_GUARD, ALLY_WARDEN, PHARAOH)) {
                var type = kind.get();
                boolean big = type == WARDEN.get() || type == ALLY_WARDEN.get();
                var stats = type == PHARAOH.get() ? DesertConfig.PHARAOH : Guardian.stats(type);
                event.put(type, Monster.createMonsterAttributes()
                        .add(Attributes.MAX_HEALTH, stats.health().getDefault())
                        .add(Attributes.ATTACK_DAMAGE, stats.damage().getDefault())
                        .add(Attributes.ARMOR, stats.armor().getDefault())
                        .add(Attributes.MOVEMENT_SPEED, stats.speed().getDefault())
                        .add(Attributes.KNOCKBACK_RESISTANCE, big ? 0.9 : 0.4)
                        .add(Attributes.FOLLOW_RANGE, 36).build());
            }
        });
    }

    static ItemStack gear(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(OasisBlocks.key(id))); }

    static final class Guardian extends Monster {
        Guardian(EntityType<? extends Guardian> type, Level level) {
            super(type, level);
            xpReward = friendly() ? 0 : large() ? 25 : 10;
            if (friendly()) setPersistenceRequired();
        }

        boolean large() { return getType() == WARDEN.get() || getType() == ALLY_WARDEN.get(); }
        boolean friendly() { return getType() == ALLY_GUARD.get() || getType() == ALLY_WARDEN.get(); }
        static DesertConfig.MobStats stats(EntityType<?> type) {
            if (type == ALLY_GUARD.get()) return DesertConfig.ALLY_GUARD;
            if (type == ALLY_WARDEN.get()) return DesertConfig.ALLY_WARDEN;
            return type == WARDEN.get() ? DesertConfig.WARDEN : DesertConfig.GUARD;
        }

        @Override protected boolean shouldDespawnInPeaceful() { return !friendly(); }
        @Override public boolean canAttack(LivingEntity victim) {
            if (victim instanceof Guardian guard) return friendly() != guard.friendly() && super.canAttack(victim);
            return (!friendly() || victim instanceof Enemy) && super.canAttack(victim);
        }

        @Override protected void registerGoals() {
            var plan = new FaunaGoals(this);
            plan.act(1, new MeleeAttackGoal(this, 1.05, true));
            plan.act(4, new MoveTowardsRestrictionGoal(this, 1));
            plan.wander(5, 0.8);
            plan.observe(6, 7, 8);
            plan.target(1, new HurtByTargetGoal(this).setAlertOthers());
            if (friendly()) {
                plan.hunt(2, Monster.class);
            } else {
                plan.hunt(2, Player.class);
                plan.hunt(3, Guardian.class);
            }
        }

        @Override public void tick() {
            if (!level().isClientSide && !getPersistentData().getBoolean("AtumStatsApplied")) {
                stats(getType()).apply(this);
                if (!large() && getMainHandItem().isEmpty()) {
                    String weapon = List.of("sword", "club", "greatsword", "khopesh").get(random.nextInt(4));
                    setItemSlot(EquipmentSlot.MAINHAND, gear("stoneguard_" + weapon));
                    if (weapon.equals("sword") || weapon.equals("khopesh")) setItemSlot(EquipmentSlot.OFFHAND, gear("stoneguard_shield"));
                }
            }
            super.tick();
        }

        @Override public boolean doHurtTarget(Entity target) {
            boolean hit = super.doHurtTarget(target);
            if (hit && large() && target instanceof LivingEntity victim) {
                victim.knockback(0.45, getX()-victim.getX(), getZ()-victim.getZ());
            }
            return hit;
        }
    }

    static final class Pharaoh extends Monster implements RangedAttackMob {
        @Override public net.minecraft.world.entity.MobType getMobType() {
            return net.minecraft.world.entity.MobType.UNDEAD;
        }

        private static final EntityDataAccessor<Integer> GOD = SynchedEntityData.defineId(Pharaoh.class, EntityDataSerializers.INT);
        private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
        private BlockPos home;
        private boolean dedicated;
        private int waves;

        Pharaoh(EntityType<? extends Pharaoh> type, Level level) {
            super(type, level);
            setPersistenceRequired();
            xpReward = 100;
            if (!level.isClientSide) entityData.set(GOD, random.nextInt(Masonry.GODS.size()));
        }

        @Override protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(GOD, 0);
        }

        String god() { return Masonry.GODS.get(entityData.get(GOD)); }

        @Override protected Component getTypeName() {
            if (prefixes.isEmpty() || suffixes.isEmpty() || getUUID()==null) return super.getTypeName();
            var choice=new java.util.SplittableRandom(getUUID().getLeastSignificantBits() ^ getUUID().getMostSignificantBits());
            return Component.translatable(prefixes.get(choice.nextInt(prefixes.size())))
                    .append(Component.translatable(suffixes.get(choice.nextInt(suffixes.size()))))
                    .append(" "+NUMBERS[choice.nextInt(NUMBERS.length)])
                    .withStyle(style->style.withColor(God.valueOf(god().toUpperCase(java.util.Locale.ROOT)).getColor()));
        }

        void bind(BlockPos pos, String god) {
            home = pos.immutable();
            dedicated = Masonry.GODS.contains(god);
            if (dedicated) entityData.set(GOD, Masonry.GODS.indexOf(god));
            restrictTo(home, 15);
        }

        @Override protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new MoveTowardsRestrictionGoal(this, 1.2));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false) {
                @Override public boolean canUse() {
                    return getTarget() != null && distanceToSqr(getTarget()) < 10 && super.canUse();
                }
                @Override public boolean canContinueToUse() {
                    return getTarget() != null && distanceToSqr(getTarget()) < 16 && super.canContinueToUse();
                }
            });
            goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 20, 60, 18));
            goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
            goalSelector.addGoal(7, new RandomLookAroundGoal(this));
            targetSelector.addGoal(1, new HurtByTargetGoal(this, MummyEntity.class));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }

        @Override public void performRangedAttack(LivingEntity target, float distance) {
            var orb = new PharaohOrb(this);
            orb.shoot(target.getX()-getX(), target.getY(0.5)-orb.getY(), target.getZ()-getZ(), 1.25F, 0.8F);
            level().addFreshEntity(orb);
        }

        @Override public void tick() {
            if (!level().isClientSide && !getPersistentData().getBoolean("AtumStatsApplied")) {
                DesertConfig.PHARAOH.apply(this);
                if (getMainHandItem().isEmpty()) {
                    setItemSlot(EquipmentSlot.MAINHAND, gear("scepter_" + god()));
                    setDropChance(EquipmentSlot.MAINHAND, 0);
                }
            }
            super.tick();
        }

        @Override protected void customServerAiStep() {
            super.customServerAiStep();
            float ratio = getHealth() / getMaxHealth();
            bar.setProgress(net.minecraft.util.Mth.clamp(ratio, 0, 1));
            bar.setName(getDisplayName());
            if (waves < 3 && ratio <= (3-waves)*0.25F && isAlive()) {
                waves++;
                var server = (ServerLevel)level();
                for (int side : new int[]{-1, 1}) {
                    var mummy = DesertMobs.MUMMY.get().create(server);
                    if (mummy == null) continue;
                    for (int i = 0; i < 8; i++) {
                        BlockPos pos = blockPosition().offset(side * (2+i%2), (i/2)%2, i/4 == 0 ? -1 : 1);
                        mummy.moveTo(pos, getYRot(), 0);
                        if (!server.noCollision(mummy) || server.isEmptyBlock(pos.below())) continue;
                        mummy.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null, null);
                        mummy.setTarget(getTarget());
                        server.addFreshEntityWithPassengers(mummy);
                        break;
                    }
                }
            }
            if (god().equals("osiris") && tickCount % 60 == 0 && isAlive()) heal(6);
        }

        @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bar.addPlayer(player); }
        @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bar.removePlayer(player); }

        @Override protected net.minecraft.resources.ResourceLocation getDefaultLootTable() {
            return OasisBlocks.key("gods/" + (dedicated ? god() : "all"));
        }

        @Override public void knockback(double strength,double x,double z) {
            super.knockback(god().equals("ptah")?strength:strength*0.2,x,z);
        }

        @Override public void die(DamageSource cause) {
            boolean alreadyDead=dead;
            super.die(cause);
            if (alreadyDead || !dead || !(level() instanceof ServerLevel level)) return;
            if (cause.getEntity() instanceof Player killer) {
                killer.addEffect(new net.minecraft.world.effect.MobEffectInstance(Marked.MARK.get(),2400,0,false,false,true),this);
                var text=getDisplayName().copy().append(" ").append(Component.translatable("chat.atum.kill_pharaoh"))
                        .append(" ").append(killer.getDisplayName());
                if (DesertConfig.ANNOUNCE_PHARAOH.get()) level.getServer().getPlayerList().broadcastSystemMessage(text,false);
            }
            if (home!=null && level.getBlockEntity(home) instanceof Sarcophagus.Tomb tomb)
                tomb.release(level,getUUID(),true);
        }

        @Override public void remove(RemovalReason reason) {
            if (reason.shouldDestroy() && home != null && level() instanceof ServerLevel server
                    && server.getBlockEntity(home) instanceof Sarcophagus.Tomb tomb) {
                tomb.release(server, getUUID(), reason == RemovalReason.KILLED && isDeadOrDying());
            }
            super.remove(reason);
        }

        @Override public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putInt("Divinity", entityData.get(GOD));
            tag.putBoolean("Dedicated", dedicated);
            tag.putInt("Waves", waves);
            if (home != null) tag.putLong("Sarcophagus", home.asLong());
        }

        @Override public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            entityData.set(GOD, Math.floorMod(tag.getInt("Divinity"), Masonry.GODS.size()));
            waves = tag.getInt("Waves");
            if (tag.contains("Sarcophagus")) bind(BlockPos.of(tag.getLong("Sarcophagus")), tag.getBoolean("Dedicated") ? god() : "");
        }
    }
}
