package com.hp.sandbound;

import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.LevelTickEvent;

final class PyramidRelease extends SavedData {
    private final ArrayDeque<Section> pending=new ArrayDeque<>();
    private record Section(BlockPos min,BlockPos max,int cursor) {}

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((LevelTickEvent event)->{
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
            if (event.level instanceof ServerLevel level && level.dimension()==BasinPortal.ATUM) {
                var work=get(level);
                if (!work.pending.isEmpty()) work.process(level);
            }
        });
    }

    static PyramidRelease get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PyramidRelease::load, PyramidRelease::new,Sandbound.MOD_ID+"_release");
    }

    void enqueue(BlockPos left,Direction front) {
        // 左半石棺位于模板坐标 15、2、28。按实际朝向计算边界，再切成不跨区块的小段。
        var side=front.getClockWise();
        var a=left.relative(side,-15).relative(front,28).below(2);
        var b=left.relative(side,16).relative(front,-3).above(20);
        int x0=Math.min(a.getX(),b.getX()), z0=Math.min(a.getZ(),b.getZ());
        for(int x=x0;x<x0+32;x=(x|15)+1) for(int z=z0;z<z0+32;z=(z|15)+1) {
            pending.add(new Section(new BlockPos(x,a.getY(),z),
                    new BlockPos(Math.min(x|15,x0+31),b.getY(),Math.min(z|15,z0+31)),0));
        }
        setDirty();
    }

    private void process(ServerLevel level) {
        for (int n=0;n<Math.min(8,pending.size());n++) {
            var part=pending.removeFirst();
            var p=part.min();
            if (level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null) {
                pending.addLast(part);
                continue;
            }
            int width=part.max().getX()-p.getX()+1;
            int depth=part.max().getZ()-p.getZ()+1;
            int total=width*depth*23, cursor=part.cursor(),changed=0;
            int limit=Math.min(total,cursor+768);
            while (cursor<limit && changed<128) {
                var pos=p.offset(cursor%width,cursor/(width*depth),cursor/width%depth);
                cursor++;
                var state=level.getBlockState(pos);
                if (state.hasProperty(TempleLocks.SEALED) && state.getValue(TempleLocks.SEALED)) {
                    var next=state.setValue(TempleLocks.SEALED,false);
                    if (state.is(OasisBlocks.get("limestone_brick_large")) && level.random.nextFloat()<0.08F)
                        next=OasisBlocks.get("limestone_brick_cracked_brick").defaultBlockState()
                                .setValue(TempleLocks.Brick.FALLS,level.isEmptyBlock(pos.below()));
                    level.setBlock(pos,next,2);
                } else if (state.getBlock() instanceof TempleTrap && level.getBlockEntity(pos) instanceof TempleTrap.Engine trap && trap.fromTemple()) {
                    level.setBlock(pos,OasisBlocks.get("limestone_brick_carved").defaultBlockState(),3);
                } else if (state.is(Blocks.SPAWNER) && level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner
                        && spawner.getPersistentData().getBoolean("AtumPyramid")) {
                    level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                } else continue;
                changed++;
            }
            if (cursor<total) pending.addLast(new Section(p,part.max(),cursor));
            setDirty();
            return;
        }
    }

    private static PyramidRelease load(CompoundTag tag) {
        var work=new PyramidRelease();
        var data=tag.getLongArray("Sections");
        for (int i=0;i+2<data.length;i+=3) {
            var min=BlockPos.of(data[i]);
            var max=BlockPos.of(data[i+1]);
            if (min.getX()>max.getX() || min.getZ()>max.getZ() || (min.getX()>>4)!=(max.getX()>>4)
                    || (min.getZ()>>4)!=(max.getZ()>>4) || max.getY()-min.getY()!=22 || data[i+2]<0 || data[i+2]>=5888) continue;
            work.pending.add(new Section(min,max,(int)data[i+2]));
        }
        return work;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        long[] data=new long[pending.size()*3];
        int i=0;
        for (var part:pending) {
            data[i++]=part.min().asLong();
            data[i++]=part.max().asLong();
            data[i++]=part.cursor();
        }
        tag.putLongArray("Sections",data);
        return tag;
    }
}
