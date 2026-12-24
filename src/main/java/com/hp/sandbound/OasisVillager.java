package com.hp.sandbound;

import com.google.common.collect.ImmutableSet;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;

final class OasisVillager extends Villager {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE,"atum");
    static final Supplier<EntityType<OasisVillager>> MALE = resident("villager_male");
    static final Supplier<EntityType<OasisVillager>> FEMALE = resident("villager_female");
    private static final DeferredRegister<PoiType> SITES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE,"atum");
    private static final DeferredRegister<VillagerProfession> JOBS = DeferredRegister.create(Registries.VILLAGER_PROFESSION,"atum");
    private static final Map<Item,Integer> VALUES = new HashMap<>();
    private int appraisal;

    private static Supplier<EntityType<OasisVillager>> resident(String name) {
        return TYPES.register(name, () -> EntityType.Builder.of(OasisVillager::new,MobCategory.MISC)
                .sized(0.6F,1.95F).clientTrackingRange(10).build("atum:"+name));
    }

    private static void workstation(String name,List<String> ids) {
        var site=SITES.register(name,() -> new PoiType(ids.stream().map(OasisBlocks::get)
                .flatMap(b -> b.getStateDefinition().getPossibleStates().stream()).collect(Collectors.toSet()),1,1));
        JOBS.register(name,() -> new VillagerProfession("atum:"+name,h -> h.is(site.getKey()),h -> h.is(site.getKey()),
                ImmutableSet.of(),ImmutableSet.of(),SoundEvents.VILLAGER_WORK_MASON));
    }

    static void register(IEventBus bus, DeferredRegister<net.minecraft.world.item.Item> items) {
        workstation("curator",DisplayCase.NAMES);
        workstation("glassblower",List.of("glassblower_furnace"));
        TYPES.register(bus);
        SITES.register(bus);
        JOBS.register(bus);
        items.register("villager_spawn_egg",() -> new net.minecraftforge.common.ForgeSpawnEggItem(
                MALE,0x946f4e,0xdfc695,new Item.Properties()) {
            @Override public EntityType<?> getType(net.minecraft.nbt.CompoundTag tag) {
                var selected=super.getType(tag);
                return selected==MALE.get() && java.util.concurrent.ThreadLocalRandom.current().nextBoolean() ? FEMALE.get() : selected;
            }
        });
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MALE.get(),Villager.createAttributes().build());
            event.put(FEMALE.get(),Villager.createAttributes().build());
        });
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            var forms=List.of("ring","necklace","brooch","bracelet","idol");
            var gems=List.of("silver","gold","sapphire","ruby","emerald","diamond");
            double[] shape={1,1.5,2,2.5,3.5}, material={1,1.5,2,2.5,3.5,5};
            for(int i=0;i<forms.size();i++) for(int j=0;j<gems.size();j++)
                VALUES.put(DesertFauna.item("relic_"+gems.get(j)+"_"+forms.get(i)),(int)(shape[i]*material[j]));
        }));
    }

    OasisVillager(EntityType<? extends OasisVillager> type,Level level) { super(type,level,VillagerType.DESERT); }
    String sex() { return getType()==FEMALE.get() ? "female" : "male"; }
    String job() {
        String id=BuiltInRegistries.VILLAGER_PROFESSION.getKey(getVillagerData().getProfession()).getPath();
        return switch(id) {
            case "cleric" -> "alchemist";
            case "leatherworker" -> "hunter";
            case "shepherd" -> "tailor";
            default -> id;
        };
    }

    @Override protected Component getTypeName() {
        return Component.translatable("entity.atum.villager_"+sex()+".human."+job());
    }

    @Override protected void updateTrades() {
        var listings=OasisMarket.listings(job(),getVillagerData().getLevel());
        if (listings.length>0) addOffersFromItemListings(getOffers(),listings,2);
        else if (!job().equals("curator")) super.updateTrades();
    }

    @Override public Villager getBreedOffspring(ServerLevel level,AgeableMob mate) {
        var child=(random.nextBoolean()?MALE:FEMALE).get().create(level);
        if (child!=null) child.finalizeSpawn(level,level.getCurrentDifficultyAt(blockPosition()),MobSpawnType.BREEDING,null, null);
        return child;
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("AtumVillagerData")) {
            var saved=tag.getCompound("AtumVillagerData");
            String job=saved.getString("profession").replace("atum:","");
            var id=switch(job) {
                case "alchemist" -> "cleric";
                case "hunter" -> "leatherworker";
                case "tailor" -> "shepherd";
                case "curator","glassblower" -> "atum:"+job;
                default -> job;
            };
            BuiltInRegistries.VILLAGER_PROFESSION.getOptional(new net.minecraft.resources.ResourceLocation(id))
                    .ifPresent(value -> setVillagerData(getVillagerData().setProfession(value).setLevel(net.minecraft.util.Mth.clamp(saved.getInt("level"),1,5))));
        }
        appraisal=tag.getInt("Appraisal");
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Appraisal",appraisal);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server) || isBaby() || isSleeping() || isTrading()) return;
        if (appraisal>0) {
            if (--appraisal==0) finishAppraisal(server);
            return;
        }
        if (getVillagerData().getProfession()==VillagerProfession.NONE && (tickCount+getId())%80==0
                && !getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)
                && !getBrain().hasMemoryValue(MemoryModuleType.POTENTIAL_JOB_SITE)) {
            // 仅本地村民主动认领附属工作站，不让主世界村民误领。
            server.getPoiManager().take(h -> h.is(net.minecraft.resources.ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
                            OasisBlocks.key("curator"))) || h.is(net.minecraft.resources.ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
                            OasisBlocks.key("glassblower"))), (h,p) -> true,blockPosition(),16)
                    .ifPresent(p -> getBrain().setMemory(MemoryModuleType.POTENTIAL_JOB_SITE,GlobalPos.of(level().dimension(),p)));
        }
        if ((tickCount+getId())%20==0 && job().equals("curator") && getOffhandItem().isEmpty()
                && server.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) {
            for (var drop : server.getEntitiesOfClass(ItemEntity.class,getBoundingBox().inflate(6,2,6),
                    e -> !e.hasPickUpDelay() && VALUES.containsKey(e.getItem().getItem()))) {
                if (distanceToSqr(drop)>2) getNavigation().moveTo(drop,0.55);
                else {
                    var input=drop.getItem().copy();
                    accept(input);
                    if (input.isEmpty()) drop.discard(); else drop.setItem(input);
                }
                break;
            }
        }
    }

    @Override public InteractionResult mobInteract(Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if (job().equals("curator") && !isBaby() && !isSleeping() && !isTrading() && VALUES.containsKey(stack.getItem())) {
            if (!getOffhandItem().isEmpty()) return InteractionResult.FAIL;
            if (!level().isClientSide) accept(player.isCreative()?stack.copy():stack);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player,hand);
    }

    private void accept(ItemStack stack) {
        setItemSlot(EquipmentSlot.OFFHAND,stack.split(1));
        setDropChance(EquipmentSlot.OFFHAND,2);
        appraisal=60;
    }

    private void finishAppraisal(ServerLevel server) {
        Integer amount=VALUES.get(getOffhandItem().getItem());
        if (amount==null) return;
        var coins=new ItemEntity(server,getX(),getEyeY()-0.35,getZ(),new ItemStack(DesertFauna.item("coin_gold"),amount));
        coins.setDefaultPickUpDelay();
        if (server.addFreshEntity(coins)) {
            setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            playSound(SoundEvents.VILLAGER_YES,0.8F,1);
        } else appraisal=40;
    }
}
