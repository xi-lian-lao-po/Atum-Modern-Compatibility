package com.hp.sandbound;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.LevelTickEvent;

final class DesertPatrol {
    static void register() {
        MinecraftForge.EVENT_BUS.addListener((LevelTickEvent event) -> {
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
            if (event.level instanceof ServerLevel level && level.dimension()==BasinPortal.ATUM
                    && !level.players().isEmpty() && level.getGameTime()%20==0) {
                attempt(level);
                if (level.getGameTime()%1200==0) villageServal(level);
            }
        });
    }

    private static void villageServal(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        var player=level.getRandomPlayer();
        if (player==null || player.isSpectator()) return;
        var rng=level.random;
        var column=player.blockPosition().offset((8+rng.nextInt(24))*(rng.nextBoolean()?1:-1),0,
                (8+rng.nextInt(24))*(rng.nextBoolean()?1:-1));
        if (!level.hasChunksAt(column.getX()-10,column.getZ()-10,column.getX()+10,column.getZ()+10)
                || !level.getWorldBorder().isWithinBounds(column)) return;
        var pos=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
        if (!level.isCloseToVillage(pos,2) || !net.minecraft.world.level.NaturalSpawner.isSpawnPositionOk(net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,level,pos,DesertFauna.SERVAL.get())) return;
        if (level.getPoiManager().getCountInRange(site -> site.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME),
                pos,48,net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.IS_OCCUPIED)<5) return;
        if (level.getEntitiesOfClass(ServalEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(48,8,48)).size()>=5) return;
        var serval=DesertFauna.SERVAL.get().create(level);
        if (serval==null) return;
        serval.moveTo(pos,0,0);
        serval.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.NATURAL,null, null);
        level.addFreshEntity(serval);
    }

    private static void attempt(ServerLevel level) {
        int frequency=DesertConfig.PATROL.get();
        var rng=level.random;
        if (frequency==0 || level.getDifficulty()==Difficulty.PEACEFUL || !level.isDay()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.getGameRules().getBoolean(GameRules.RULE_DO_PATROL_SPAWNING)
                || !DesertConfig.SERGEANT.enabled().get() || rng.nextInt(frequency)>=20) return;
        var player=level.players().get(rng.nextInt(level.players().size()));
        if (player.isSpectator() || !level.getEntitiesOfClass(SandBandit.class,player.getBoundingBox().inflate(64),
                SandBandit::isPatrolLeader).isEmpty()) return;
        var center=player.blockPosition().offset((20+rng.nextInt(20))*(rng.nextBoolean()?1:-1),0,
                (20+rng.nextInt(20))*(rng.nextBoolean()?1:-1));
        var leader=spawn(level,center,DesertMobs.SERGEANT.get());
        if (leader==null) return;
        leader.setPatrolLeader(true);
        leader.findPatrolTarget();
        int followers=2+rng.nextInt(3)+level.getDifficulty().getId();
        for (int n=0;n<followers;n++) {
            var type=switch(rng.nextInt(3)) {
                case 0 -> DesertMobs.NOMAD.get();
                case 1 -> DesertMobs.BARBARIAN.get();
                default -> DesertMobs.BRIGAND.get();
            };
            var mob=spawn(level,center.offset(rng.nextInt(9)-4,0,rng.nextInt(9)-4),type);
            if (mob!=null) mob.setPatrolTarget(leader.getPatrolTarget());
        }
    }

    private static SandBandit spawn(ServerLevel level,BlockPos column,EntityType<SandBandit> type) {
        if (!level.hasChunkAt(column) || !level.getWorldBorder().isWithinBounds(column)) return null;
        var pos=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
        if (!level.getFluidState(pos.below()).isEmpty() || !Monster.checkAnyLightMonsterSpawnRules(
                type,level,MobSpawnType.PATROL,pos,level.random)) return null;
        var mob=type.create(level);
        if (mob==null) return null;
        mob.moveTo(pos,0,0);
        if (!level.noCollision(mob)) return null;
        mob.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.PATROL,null, null);
        return level.addFreshEntity(mob)?mob:null;
    }
}
