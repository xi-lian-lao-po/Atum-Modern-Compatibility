package com.hp.sandbound;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.network.PacketDistributor;

final class Sandstorm extends SavedData {
    private long changeAt;
    private boolean active;
    private float intensity;
    static volatile float visualTarget;

    private record Weather(float value) {}
    private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL =
            net.minecraftforge.network.NetworkRegistry.newSimpleChannel(
                    new ResourceLocation(Sandbound.MOD_ID, "sandstorm"), () -> "1", "1"::equals, "1"::equals);

    static void register(IEventBus bus) {
        CHANNEL.messageBuilder(Weather.class, 0, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder((packet, buf) -> buf.writeFloat(packet.value()))
                .decoder(buf -> new Weather(buf.readFloat()))
                .consumerMainThread((packet, ctx) -> visualTarget = net.minecraft.util.Mth.clamp(packet.value(), 0F, 1F))
                .add();
        MinecraftForge.EVENT_BUS.addListener((LevelTickEvent event) -> {
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
            if (event.level instanceof ServerLevel server && server.dimension()==BasinPortal.ATUM && server.getGameTime()%20==0) {
                server.getDataStorage().computeIfAbsent(Sandstorm::load, Sandstorm::new,Sandbound.MOD_ID+"_storm").update(server);
            }
        });
    }

    private static Sandstorm load(CompoundTag tag) {
        var state=new Sandstorm();
        state.active=tag.getBoolean("Storm");
        state.changeAt=tag.getLong("ChangeAt");
        state.intensity=tag.getFloat("Strength");
        return state;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Storm",active);
        tag.putLong("ChangeAt",changeAt);
        tag.putFloat("Strength",intensity);
        return tag;
    }

    private void update(ServerLevel level) {
        long now=level.getGameTime();
        var random=level.random;
        if (now>=changeAt) {
            active=changeAt!=0 && !active && DesertConfig.SANDSTORMS.get();
            changeAt=now+(active ? 6000+random.nextInt(6000) : 12000+random.nextInt(168000));
            setDirty();
        }
        if (!DesertConfig.SANDSTORMS.get() && active) { active=false; setDirty(); }
        float before=intensity;
        intensity=net.minecraft.util.Mth.clamp(intensity+(active?1F:-1F)/Math.max(1,DesertConfig.STORM_TRANSITION.get()),0,1);
        if (before!=intensity) setDirty();
        int rarity=DesertConfig.SAND_LAYER_CHANCE.get();
        var packet=new Weather(intensity);
        for (var player:level.players()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            if (player.isSpectator() || rarity==0 || intensity<0.9F) continue;
            // 只抽样玩家附近的活跃区块，重叠视距不额外加载新区块。
            for (int attempt=0;attempt<16;attempt++) {
                if (random.nextInt(rarity)!=0) continue;
                var column=player.blockPosition().offset(random.nextInt(161)-80,0,random.nextInt(161)-80);
                if (!level.hasChunkAt(column) || !level.isPositionEntityTicking(column)) continue;
                BlockPos pos=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
                var layer=OasisBlocks.get("sand_layer");
                if (level.getBlockState(pos.below()).is(layer)) pos=pos.below();
                var state=level.getBlockState(pos);
                var soil=level.getBlockState(pos.below());
                if (!soil.is(OasisBlocks.get("sand")) && !soil.is(OasisBlocks.get("limestone_gravel"))) continue;
                if (!state.isAir() && !state.is(layer) || !level.canSeeSky(pos)) continue;
                int amount=state.is(layer) ? state.getValue(BlockStateProperties.LAYERS)+1 : 1;
                var next=amount>=8 ? OasisBlocks.get("sand").defaultBlockState() :
                        layer.defaultBlockState().setValue(BlockStateProperties.LAYERS,amount);
                if (next.canSurvive(level,pos) && level.isUnobstructed(next,pos,net.minecraft.world.phys.shapes.CollisionContext.empty()))
                    level.setBlockAndUpdate(pos,next);
            }
        }
    }
}
