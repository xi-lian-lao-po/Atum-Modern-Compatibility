package com.hp.sandbound;

import com.mojang.logging.LogUtils;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

final class DesertArrival extends SavedData {
    private BlockPos camp;

    private static DesertArrival load(CompoundTag tag) {
        var data=new DesertArrival();
        if (tag.contains("Camp")) data.camp=BlockPos.of(tag.getLong("Camp"));
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        if (camp!=null) tag.putLong("Camp",camp.asLong());
        return tag;
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            var data=player.getPersistentData();
            var flags=data.getCompound(Player.PERSISTED_NBT_TAG);
            if (flags.getBoolean("AtumArrivalChecked")) return;
            flags.putBoolean("AtumArrivalChecked",true);
            data.put(Player.PERSISTED_NBT_TAG,flags);
            if (!DesertConfig.START.get() || player.level().dimension()!=Level.OVERWORLD
                    || player.getStats().getValue(Stats.CUSTOM,Stats.PLAY_TIME)>0 || player.getRespawnPosition()!=null) return;
            var level=player.serverLevel().getServer().getLevel(BasinPortal.ATUM);
            if (level!=null) level.getDataStorage().computeIfAbsent(DesertArrival::load, DesertArrival::new,Sandbound.MOD_ID+"_arrival").arrive(level,player);
        });
    }

    private void arrive(ServerLevel level,ServerPlayer player) {
        BlockPos anchor=camp==null?level.getSharedSpawnPos():camp;
        BlockPos landing=null;
        for (int i=0;i<49;i++) {
            int scale=camp==null?8:1;
            var column=anchor.offset(((i+24)%7-3)*scale,0,((i+24)%49/7-3)*scale);
            if (!level.getWorldBorder().isWithinBounds(column)) continue;
            var p=column.atY(Basin.surface(level,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column));
            var floor=level.getBlockState(p.below());
            if (p.getY()>=level.getMaxBuildHeight()-2 || !floor.isFaceSturdy(level,p.below(),Direction.UP)
                    || !level.isEmptyBlock(p) || !level.isEmptyBlock(p.above())) continue;
            if (camp==null && !OasisBlocks.nativeSoil(floor) && !floor.is(OasisBlocks.get("limestone"))) continue;
            landing=p;
            break;
        }
        if (landing==null) {
            LogUtils.getLogger().warn("No safe Atum starting position near {}",anchor);
            return;
        }
        player.teleportTo(level,landing.getX()+0.5,landing.getY(),landing.getZ()+0.5,Set.of(),0,0);
        if (player.serverLevel()!=level) return;
        player.setRespawnPosition(BasinPortal.ATUM,landing,0,true,false);
        if (camp!=null) return;
        camp=landing;
        setDirty();
        placeShelter(level);
        if (DesertConfig.START_PORTAL.get() && Basin.buildExit(level,camp.west(6))==null)
            LogUtils.getLogger().warn("Could not place Atum starting portal near {}",camp);
        if (level.getServer().getWorldData().worldGenOptions().generateBonusChest()) {
            for (var dir:Direction.Plane.HORIZONTAL) {
                BlockPos pos=camp.relative(dir,2);
                if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) ||
                        !level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)) continue;
                if (!level.setBlock(pos,OasisBlocks.get("palm_crate").defaultBlockState(),3)) continue;
                RandomizableContainerBlockEntity.setLootTable(level,level.random,pos,
                        OasisBlocks.key("chests/crate_bonus"));
                break;
            }
        }
    }

    private void placeShelter(ServerLevel level) {
        String name=DesertConfig.START_STRUCTURE.get().trim();
        if (name.isEmpty()) return;
        var id=ResourceLocation.tryParse(name);
        var template=id==null?null:level.getStructureManager().get(id).orElse(null);
        if (template==null) {
            LogUtils.getLogger().warn("Unknown Atum starting structure {}",name);
            return;
        }
        var size=template.getSize();
        if (size.getX()>48 || size.getZ()>48 || size.getY()>64) {
            LogUtils.getLogger().warn("Atum starting structure exceeds camp bounds: {}",name);
            return;
        }
        for (int dz:new int[]{0,6,-6,12,-12}) {
            var base=camp.offset(4,0,dz-size.getZ()/2);
            var end=base.offset(size.getX()-1,size.getY()-1,size.getZ()-1);
            if (!level.getWorldBorder().isWithinBounds(base) || !level.getWorldBorder().isWithinBounds(end)) continue;
            int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
            for (var p:BlockPos.betweenClosed(base,end.atY(base.getY()))) {
                int height=Basin.surface(level,Heightmap.Types.WORLD_SURFACE,p);
                min=Math.min(min,height);
                max=Math.max(max,height);
            }
            if (max-min>1 || Math.abs(max-camp.getY())>2 || max+size.getY()>=level.getMaxBuildHeight()) continue;
            BlockPos pos=base.atY(max);
            var settings=new StructurePlaceSettings().setIgnoreEntities(false).addProcessor(new TempleProcessor(name.equals("atum:pyramid")));
            if (template.placeInWorld(level,pos,pos,settings,level.random,2)) return;
        }
        LogUtils.getLogger().warn("No level space for Atum starting structure {} near {}",name,camp);
    }
}
