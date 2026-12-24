package com.hp.sandbound;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.registries.DeferredRegister;

final class DesertMobs {
    static final List<String> NAMES = List.of("mummy", "barbarian", "brigand", "nomad", "bandit_warlord", "assassin", "sergeant", "forsaken", "wraith", "tarantula", "bonestorm");
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "atum");
    static final Supplier<EntityType<MummyEntity>> MUMMY = define("mummy", MummyEntity::new);
    static final Supplier<EntityType<SandBandit>> BARBARIAN = define("barbarian", SandBandit::new);
    static final Supplier<EntityType<SandBandit>> BRIGAND = define("brigand", SandBandit::new);
    static final Supplier<EntityType<SandBandit>> NOMAD = define("nomad", SandBandit::new);

    static final Supplier<EntityType<SandBandit>> WARLORD = define("bandit_warlord", SandBandit::new);
    static final Supplier<EntityType<SandBandit>> ASSASSIN = define("assassin", SandBandit::new);
    static final Supplier<EntityType<SandBandit>> SERGEANT = define("sergeant", SandBandit::new);
    static final Supplier<EntityType<ForsakenEntity>> FORSAKEN = define("forsaken", ForsakenEntity::new);
    static final Supplier<EntityType<WraithEntity>> WRAITH = define("wraith", WraithEntity::new);
    static final Supplier<EntityType<Bonestorm>> STORM = define("bonestorm", Bonestorm::new);
    static final Supplier<EntityType<Bonestorm.Bone>> BONE = TYPES.register("small_bone", () ->
            EntityType.Builder.<Bonestorm.Bone>of(Bonestorm.Bone::new, MobCategory.MISC).sized(0.25F,0.25F)
                    .clientTrackingRange(6).updateInterval(1).build("atum:small_bone"));
    static final Supplier<EntityType<TarantulaEntity>> TARANTULA = TYPES.register("tarantula", () ->
            EntityType.Builder.of(TarantulaEntity::new, MobCategory.MONSTER).sized(0.8F,0.5F)
                    .clientTrackingRange(8).build("atum:tarantula"));
    static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, "atum");
    static final Supplier<net.minecraft.sounds.SoundEvent> AWAKEN = SOUNDS.register("pharaohspawn", () ->
            net.minecraft.sounds.SoundEvent.createVariableRangeEvent(OasisBlocks.key("pharaohspawn")));

    private static <T extends Monster> Supplier<EntityType<T>> define(String id, EntityType.EntityFactory<T> factory) {
        return TYPES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(0.6F, 1.8F)
                .clientTrackingRange(8).build("atum:" + id));
    }

    static void register(IEventBus bus, DeferredRegister<net.minecraft.world.item.Item> items) {
        TYPES.register(bus);
        SOUNDS.register(bus);
        Marked.EFFECTS.register(bus);
        egg(items, "assassin", ASSASSIN, 0x38302f, 0x6b2820);
        egg(items, "sergeant", SERGEANT, 0xd7be81, 0x853622);
        egg(items, "bandit_warlord", WARLORD, 0x443027, 0xcc9a51);
        egg(items, "tarantula", TARANTULA, 0x703821, 0x30150f);
        egg(items, "bonestorm", STORM, 0xc5bb9c, 0x49473a);
        egg(items, "forsaken", FORSAKEN, 0x957957, 0x483627);
        egg(items, "wraith", WRAITH, 0x655952, 0xe9db9f);
        egg(items, "mummy", MUMMY, 0xc8b793, 0x625b47);
        egg(items, "barbarian", BARBARIAN, 0x673d2c, 0xdbba7f);
        egg(items, "brigand", BRIGAND, 0x594331, 0xd78144);
        egg(items, "nomad", NOMAD, 0xa5895e, 0x494736);
        bus.addListener((EntityAttributeCreationEvent event) -> {
            attributes(event, ASSASSIN.get(),40,5,0.29,4);
            attributes(event, SERGEANT.get(),36,5,0.25,8);
            attributes(event, WARLORD.get(),250,4,0.3,10);
            attributes(event, TARANTULA.get(),15,4,0.4,0);
            attributes(event, STORM.get(),15,3,0.24,0);
            attributes(event, FORSAKEN.get(),18,3,0.3,0);
            attributes(event, WRAITH.get(),8,2,0.35,0);
            attributes(event, MUMMY.get(), 22, 3, 0.2, 2);
            attributes(event, BARBARIAN.get(), 18, 2, 0.25, 4);
            attributes(event, BRIGAND.get(), 18, 3, 0.25, 4);
            attributes(event, NOMAD.get(), 13, 2, 0.2, 2);
        });
        bus.addListener((SpawnPlacementRegisterEvent event) -> {
            event.register(MUMMY.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
            for (var kind : List.of(FORSAKEN,WRAITH,STORM)) {
                event.register(kind.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
            }
            for (var guard : List.of(TempleMobs.GUARD, TempleMobs.WARDEN)) {
                event.register(guard.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (type, level, reason, pos, rng) -> TempleMobs.Guardian.stats(type).enabled().get()
                                && Monster.checkMonsterSpawnRules(type, level, reason, pos, rng), SpawnPlacementRegisterEvent.Operation.REPLACE);
            }
            event.register(TARANTULA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, rng) -> (pos.getY() <= 62 || reason == MobSpawnType.SPAWNER)
                            && Monster.checkAnyLightMonsterSpawnRules(type,level,reason,pos,rng), SpawnPlacementRegisterEvent.Operation.REPLACE);
            for (var kind : List.of(BARBARIAN, BRIGAND, NOMAD, SERGEANT, ASSASSIN, WARLORD)) {
                event.register(kind.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (type, level, reason, pos, rng) -> SandBandit.enabled(type) && Monster.checkAnyLightMonsterSpawnRules(type,level,reason,pos,rng), SpawnPlacementRegisterEvent.Operation.REPLACE);
            }
        });
    }

    private static void attributes(EntityAttributeCreationEvent event, EntityType<? extends Monster> type,
                                   double health, double attack, double speed, double armor) {
        event.put(type, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, attack).add(Attributes.FOLLOW_RANGE, 30)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ARMOR, armor).build());
    }

    static void egg(DeferredRegister<net.minecraft.world.item.Item> items, String name, Supplier<? extends EntityType<? extends Mob>> mob,
                            int primary, int secondary) {
        items.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(mob, primary, secondary, new Item.Properties()));
    }
}
