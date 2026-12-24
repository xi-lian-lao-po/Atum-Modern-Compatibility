package com.hp.sandbound;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.registries.DeferredRegister;

final class DesertFauna {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE,"atum");
    static final Supplier<EntityType<DesertRabbitEntity>> DESERT_RABBIT = type("desert_rabbit",DesertRabbitEntity::new,MobCategory.CREATURE,0.4F,0.5F);
    static final Supplier<EntityType<DesertWolfEntity>> DESERT_WOLF = type("desert_wolf",DesertWolfEntity::new,MobCategory.CREATURE,0.8F,1.1F);
    static final Supplier<EntityType<ServalEntity>> SERVAL = type("serval",ServalEntity::new,MobCategory.CREATURE,0.6F,0.7F);
    static final Supplier<EntityType<CamelEntity>> CAMEL = type("camel",CamelEntity::new,MobCategory.CREATURE,1.35F,2.35F);
    static final Supplier<EntityType<QuailEntity>> QUAIL = type("quail",QuailEntity::new,MobCategory.CREATURE,0.4F,0.55F);
    static final Supplier<EntityType<ScarabEntity>> SCARAB = type("scarab",ScarabEntity::new,MobCategory.MONSTER,0.44F,0.25F);
    static final Supplier<EntityType<QuailEggEntity>> QUAIL_EGG = type("quail_egg",QuailEggEntity::new,MobCategory.MISC,0.25F,0.25F);
    static final Supplier<EntityType<CamelSpitEntity>> CAMEL_SPIT = type("camel_spit",CamelSpitEntity::new,MobCategory.MISC,0.25F,0.25F);

    static Item item(String name) { return BuiltInRegistries.ITEM.get(OasisBlocks.key(name)); }
    private static <T extends Entity> Supplier<EntityType<T>> type(String name, EntityType.EntityFactory<T> factory,
                                                               MobCategory group, float width, float height) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory,group).sized(width,height)
                .clientTrackingRange(9).updateInterval(group == MobCategory.MISC ? 1 : 3).build("atum:"+name));
    }

    static void register(IEventBus bus, DeferredRegister<net.minecraft.world.item.Item> items) {
        TYPES.register(bus);
        DesertMobs.egg(items,"desert_rabbit",DESERT_RABBIT,0x967450,0xe9c995);
        DesertMobs.egg(items,"desert_wolf",DESERT_WOLF,0xd0b28c,0x51483b);
        DesertMobs.egg(items,"serval",SERVAL,0xe0b272,0x381c15);
        DesertMobs.egg(items,"quail",QUAIL,0xb2a28c,0x524435);
        DesertMobs.egg(items,"camel",CAMEL,0xb98556,0xf2d799);
        DesertMobs.egg(items,"scarab",SCARAB,0x183a54,0xcb9e3e);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> DispenserBlock.registerBehavior(item("quail_egg"), new net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior() {
            @Override protected net.minecraft.world.entity.projectile.Projectile getProjectile(net.minecraft.world.level.Level level,
                    net.minecraft.core.Position pos, net.minecraft.world.item.ItemStack stack) {
                return ((QuailEggEntity.Egg)stack.getItem()).asProjectile(level, pos, stack, net.minecraft.core.Direction.UP);
            }
        })));
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(DESERT_RABBIT.get(),Rabbit.createAttributes().add(Attributes.MAX_HEALTH,5).add(Attributes.MOVEMENT_SPEED,0.3).build());
            event.put(DESERT_WOLF.get(),Wolf.createAttributes().add(Attributes.MAX_HEALTH,12).build());
            event.put(SERVAL.get(),Cat.createAttributes().build());
            event.put(QUAIL.get(),Chicken.createAttributes().add(Attributes.MOVEMENT_SPEED,0.32).build());
            event.put(CAMEL.get(),AbstractChestedHorse.createBaseChestedHorseAttributes().add(Attributes.MOVEMENT_SPEED,0.225)
                    .add(Attributes.MAX_HEALTH,20).add(Attributes.ATTACK_DAMAGE,2).add(Attributes.FOLLOW_RANGE,36)
                    .add(Attributes.JUMP_STRENGTH,0).build());
            event.put(SCARAB.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,8).add(Attributes.ATTACK_DAMAGE,2)
                    .add(Attributes.MOVEMENT_SPEED,0.25).build());
        });
        bus.addListener((SpawnPlacementRegisterEvent event) -> {
            for (var species : List.of(DESERT_RABBIT,DESERT_WOLF,QUAIL,CAMEL,SERVAL)) {
                event.register(species.get(),SpawnPlacements.Type.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (type,world,reason,pos,random) -> OasisBlocks.nativeSoil(world.getBlockState(pos.below()))
                                && (reason == MobSpawnType.SPAWNER || world.getRawBrightness(pos,0)>8),
                        SpawnPlacementRegisterEvent.Operation.REPLACE);
            }
            event.register(SCARAB.get(),SpawnPlacements.Type.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        });
    }
}
