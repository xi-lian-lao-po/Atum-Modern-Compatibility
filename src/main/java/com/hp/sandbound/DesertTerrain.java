package com.hp.sandbound;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

final class DesertTerrain extends Feature<NoneFeatureConfiguration> {
    static final List<String> TYPES = List.of("limestone_dungeon", "limestone_spike", "anput_patch", "drift", "spring_pool");
    private final String type;

    DesertTerrain(String type) {
        super(NoneFeatureConfiguration.CODEC);
        this.type = type;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        var random = context.random();
        return switch (type) {
            case "limestone_dungeon" -> dungeon(level, origin, random);
            case "limestone_spike" -> spike(level, origin, random);
            case "anput_patch" -> spores(level, origin, random);
            case "spring_pool" -> pool(level, origin, random);
            case "drift" -> drifts(level, origin, random);
            default -> false;
        };
    }

    private static boolean natural(BlockState state) {
        return OasisBlocks.nativeSoil(state) || state.is(OasisBlocks.get("limestone")) ||
                state.is(OasisBlocks.get("limestone_gravel")) || state.is(OasisBlocks.get("alabaster")) ||
                state.is(OasisBlocks.get("porphyry"));
    }

    private static boolean dungeon(WorldGenLevel level, BlockPos center, RandomSource random) {
        int rx = 3 + random.nextInt(2), rz = 3 + random.nextInt(2), exits = 0;
        // 先验证整个包围盒，避免在密闭岩层、积水或已有建筑中挖出半间地牢。
        for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
            BlockPos floor = center.offset(x, 0, z);
            if (!level.ensureCanWrite(floor) || !natural(level.getBlockState(floor.below()))
                    || !natural(level.getBlockState(floor.above(3)))) return false;
            for (int y = 0; y < 3; y++) {
                var state = level.getBlockState(floor.above(y));
                if (!state.isAir() && !natural(state)) return false;
            }
            if ((Math.abs(x) == rx || Math.abs(z) == rz) && level.isEmptyBlock(floor) && level.isEmptyBlock(floor.above())) exits++;
        }
        if (exits == 0 || exits > 5) return false;
        BlockState stone = OasisBlocks.get("limestone_brick_large").defaultBlockState();
        BlockState cracked = OasisBlocks.get("limestone_brick_cracked_brick").defaultBlockState();
        for (int x = -rx; x <= rx; x++) for (int z = -rz; z <= rz; z++) {
            BlockPos base = center.offset(x, 0, z);
            boolean wall = Math.abs(x) == rx || Math.abs(z) == rz;
            level.setBlock(base.below(), random.nextInt(4) == 0 ? stone : cracked, 2);
            for (int y = 0; y < 3; y++) {
                BlockPos pos = base.above(y);
                if (!wall) level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
                else if (!level.isEmptyBlock(pos)) level.setBlock(pos, random.nextInt(5) == 0 ? cracked : stone, 2);
            }
        }
        for (int side : new int[]{-1,1}) {
            for (int attempt=0; attempt<3; attempt++) {
                BlockPos pos = center.offset(side*(rx-1),0,random.nextInt(2*rz-3)-rz+2);
                if (level.isEmptyBlock(pos.offset(side,0,0))) continue;
                level.setBlock(pos,OasisBlocks.get("deadwood_crate").defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING,side<0?Direction.EAST:Direction.WEST),2);
                RandomizableContainerBlockEntity.setLootTable(level, random, pos, OasisBlocks.key("chests/crate"));
                break;
            }
        }
        level.setBlock(center, Blocks.SPAWNER.defaultBlockState(), 2);
        if (level.getBlockEntity(center) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(switch (random.nextInt(6)) {
                case 0 -> DesertMobs.WRAITH.get();
                case 1 -> TempleMobs.GUARD.get();
                case 2 -> DesertMobs.MUMMY.get();
                case 3 -> DesertMobs.STORM.get();
                case 4 -> DesertMobs.TARANTULA.get();
                default -> DesertMobs.FORSAKEN.get();
            }, random);
        }
        return true;
    }

    private static boolean spike(WorldGenLevel level, BlockPos base, RandomSource random) {
        if (!natural(level.getBlockState(base.below())) || !level.isEmptyBlock(base)) return false;
        int height = 7 + random.nextInt(12);
        double radius = 1.6 + random.nextDouble()*1.8;
        var rock = OasisBlocks.get("limestone").defaultBlockState();
        for (int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) {
            double distance = Math.sqrt(x*x+z*z);
            if (distance>radius) continue;
            var pos=base.offset(x,0,z);
            if (!level.ensureCanWrite(pos) || !natural(level.getBlockState(pos.below(4)))) continue;
            int top = (int)(height*(1-distance/radius)) + random.nextInt(2);
            for(int y=-3;y<top;y++) {
                var state=level.getBlockState(pos.above(y));
                if (!state.isAir() && !natural(state)) break;
                level.setBlock(pos.above(y),rock,2);
            }
        }
        return level.getBlockState(base).is(rock.getBlock());
    }

    private static boolean spores(WorldGenLevel level, BlockPos origin, RandomSource random) {
        boolean found=false;
        for (int i=0;i<28;i++) {
            var pos=level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,origin.offset(random.nextInt(13)-6,0,random.nextInt(13)-6));
            // 树冠下的阴影可供孢子生长，地表高度指向树顶，先沿树冠下探。
            for (int depth=0;depth<9 && (level.isEmptyBlock(pos.below()) || level.getBlockState(pos.below()).is(OasisBlocks.get("dry_leaves"))
                    || level.getBlockState(pos.below()).is(OasisBlocks.get("deadwood_branch")));depth++) pos=pos.below();
            if (!level.ensureCanWrite(pos) || !level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).is(OasisBlocks.get("sand"))) continue;
            boolean nearTree=false;
            for (var dir:Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(dir)).is(OasisBlocks.get("deadwood_log"))) nearTree=true;
            }
            if (nearTree) found |= level.setBlock(pos,OasisBlocks.get("anputs_fingers").defaultBlockState().setValue(BeetrootBlock.AGE,random.nextInt(4)),2);
        }
        return found;
    }

    private static boolean drifts(WorldGenLevel level, BlockPos origin, RandomSource random) {
        boolean changed=false;
        var sand=OasisBlocks.get("sand");
        var layer=OasisBlocks.get("sand_layer").defaultBlockState();
        for(int x=0;x<16;x++) for(int z=0;z<16;z++) {
            BlockPos pos=level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,origin.offset(x,0,z));
            if (!level.getBlockState(pos.below()).is(sand) || !level.isEmptyBlock(pos)) continue;
            int sides=0;
            for (var dir:Direction.Plane.HORIZONTAL) if (level.getBlockState(pos.relative(dir)).is(sand)) sides++;
            if (sides>0) changed |= level.setBlock(pos,layer.setValue(BlockStateProperties.LAYERS,Math.min(7,sides*2+random.nextInt(2))),2);
        }
        return changed;
    }

    private static boolean pool(WorldGenLevel level, BlockPos origin, RandomSource random) {
        int rx=3+random.nextInt(3),rz=3+random.nextInt(3);
        for(int x=-rx;x<=rx;x++) for(int z=-rz;z<=rz;z++) {
            var p=origin.offset(x,0,z);
            if (!level.ensureCanWrite(p) || !level.isEmptyBlock(p)) return false;
            for(int y=1;y<=3;y++) if (!natural(level.getBlockState(p.below(y)))) return false;
        }
        for(int x=1-rx;x<rx;x++) for(int z=1-rz;z<rz;z++) {
            double r=(double)(x*x)/(rx*rx)+(double)(z*z)/(rz*rz);
            if(r>0.86+random.nextFloat()*0.14) continue;
            BlockPos p=origin.offset(x,-1,z);
            level.setBlock(p,Blocks.WATER.defaultBlockState(),2);
            if(r<0.45) level.setBlock(p.below(),Blocks.WATER.defaultBlockState(),2);
        }
        return true;
    }
}
