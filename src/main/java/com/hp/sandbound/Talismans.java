package com.hp.sandbound;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;

public final class Talismans extends Item implements IArtifact {
    private static final String INVENTORY = "atum_modern_compat:osiris_inventory";
    private static final UUID SPEED = java.util.UUID.fromString("72b5b5ae-c501-5703-a60a-6617b036c84b");
    private static final Map<Player, State> STATES = new WeakHashMap<>();
    private static boolean curios;
    private final God god;

    private static final class State {
        boolean hidden;
        int revealed;
        int healing;
        BlockPos lastStep;
        double x, y, z;
    }

    Talismans(God god) {
        super((god == God.OSIRIS ? new Properties().durability(1000) : new Properties().stacksTo(1)).rarity(Rarity.RARE));
        this.god = god;
    }

    @Override
    public God getGod() {
        return god;
    }

    static void define(Map<String, Supplier<Item>> entries) {
        entries.put("osiris_mercy", () -> new Talismans(God.OSIRIS));
        entries.put("isis_healing", () -> new Talismans(God.ISIS));
        entries.put("ras_step", () -> new Talismans(God.RA));
        entries.put("nepthys_guard", () -> new Talismans(God.NEPTHYS));
        entries.put("nuits_vanishing", () -> new Talismans(God.NUIT));
        entries.put("shus_swiftness", () -> new Talismans(God.SHU));
    }

    static void register() {
        curios = ModList.get().isLoaded("curios");
        if (curios) CurioLink.register();
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(Talismans::tick);
        bus.addListener(Talismans::damage);
        bus.addListener(Talismans::restore);
        bus.addListener((LivingChangeTargetEvent event) -> {
            if (event.getNewTarget() instanceof ServerPlayer player) {
                State state = STATES.get(player);
                if (state != null && state.hidden) event.setNewTarget(null);
            }
        });
    }

    static void collect(ItemStack stack, EnumMap<God, ItemStack> charms) {
        if (!stack.isEmpty() && stack.getItem() instanceof Talismans charm) charms.putIfAbsent(charm.god, stack);
    }

    private static EnumMap<God, ItemStack> equipment(Player player) {
        var charms = new EnumMap<God, ItemStack>(God.class);
        if (curios) CurioLink.collect(player, charms);
        collect(player.getOffhandItem(), charms);
        collect(player.getMainHandItem(), charms);
        return charms;
    }

    private static void tick(PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player) || !player.isAlive()) return;
        var charms = equipment(player);
        var state = STATES.computeIfAbsent(player, ignored -> new State());
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            boolean boosted = charms.containsKey(God.SHU);
            if (boosted && speed.getModifier(SPEED) == null) {
                speed.addTransientModifier(new AttributeModifier(SPEED, "atum.shu_swiftness", 0.025, AttributeModifier.Operation.ADDITION));
            } else if (!boosted && speed.getModifier(SPEED) != null) speed.removeModifier(SPEED);
        }
        if (charms.containsKey(God.ISIS) && player.getHealth() < player.getMaxHealth()) {
            if (++state.healing >= 40) {
                player.heal(1);
                state.healing = 0;
            }
        } else state.healing = 0;
        if (state.revealed > 0) state.revealed--;
        boolean still = !player.isPassenger() && player.distanceToSqr(state.x, state.y, state.z) < 0.000001;
        if (still && charms.containsKey(God.NUIT) && state.revealed == 0) {
            if (!player.isInvisible()) {
                state.hidden = true;
                player.setInvisible(true);
            }
        } else reveal(player, state);
        state.x = player.getX();
        state.y = player.getY();
        state.z = player.getZ();
        if (charms.containsKey(God.RA)) {
            var center = player.blockPosition();
            if (!center.equals(state.lastStep)) {
                walk(player, center);
                state.lastStep = center;
            }
        } else state.lastStep = null;
    }

    private static void reveal(Player player, State state) {
        if (!state.hidden) return;
        state.hidden = false;
        if (!player.hasEffect(MobEffects.INVISIBILITY) && !player.isSpectator()) player.setInvisible(false);
    }

    private static void damage(LivingHurtEvent event) {
        var attacker = event.getSource().getEntity();
        if (attacker instanceof ServerPlayer player) {
            var state = STATES.get(player);
            if (state != null && state.hidden) {
                reveal(player, state);
                state.revealed = 200;
            }
        }
        if (attacker instanceof net.minecraft.world.entity.LivingEntity living && living.getMobType() == net.minecraft.world.entity.MobType.UNDEAD
                && event.getEntity() instanceof ServerPlayer player && equipment(player).containsKey(God.NEPTHYS)) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }

    private static void walk(ServerPlayer player, BlockPos center) {
        var level = player.serverLevel();
        var stone = OasisBlocks.get("ra_stone").defaultBlockState();
        for (var pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, -1, 2))) {
            if (!pos.closerToCenterThan(player.position(), 2) || !level.getBlockState(pos.above()).isAir()) continue;
            var fluid = level.getFluidState(pos);
            if (!fluid.is(FluidTags.LAVA) || !fluid.isSource() || !level.getBlockState(pos).is(Blocks.LAVA)) continue;
            if (!level.mayInteract(player, pos) || !level.isUnobstructed(stone, pos, CollisionContext.empty())) continue;
            if (!ForgeEventFactory.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, pos), Direction.UP)) {
                level.setBlockAndUpdate(pos, stone);
            }
        }
    }

    static boolean saved(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).contains(INVENTORY, Tag.TAG_LIST);
    }

    public static void protectEquipment(ServerPlayer player) {
        if (saved(player) || !player.isDeadOrDying()) return;
        var charm = equipment(player).get(God.OSIRIS);
        if (charm == null) return;
        charm.hurtAndBreak(334, player, ignored -> player.stopUsingItem());
        var root = player.getPersistentData();
        var persistent = root.getCompound(Player.PERSISTED_NBT_TAG);
        persistent.put(INVENTORY, player.getInventory().save(new ListTag()));
        root.put(Player.PERSISTED_NBT_TAG, persistent);
        player.getInventory().clearContent();
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1, 1);
    }

    private static void restore(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getEntity() instanceof ServerPlayer player) || !saved(player)) return;
        var persistent = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var retained = new Inventory(player);
        retained.load(persistent.getList(INVENTORY, Tag.TAG_COMPOUND));
        persistent.remove(INVENTORY);
        var inventory = player.getInventory();
        for (int slot = 0; slot < retained.getContainerSize(); slot++) {
            var stack = retained.getItem(slot);
            if (stack.isEmpty()) continue;
            if (inventory.getItem(slot).isEmpty()) inventory.setItem(slot, stack);
            else {
                inventory.add(stack);
                if (!stack.isEmpty()) player.drop(stack, false);
            }
        }
    }
}
