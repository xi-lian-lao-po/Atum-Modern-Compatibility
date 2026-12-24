package com.hp.sandbound;

import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

final class DesertVegetation extends Feature<NoneFeatureConfiguration> {
    static final List<String> TYPES = List.of("palm_tree", "deadwood_tree", "oasis_grass", "dry_grass", "shrub", "papyrus", "weed");
    private final String type;

    DesertVegetation(String type) {
        super(NoneFeatureConfiguration.CODEC);
        this.type = type;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var world = context.level();
        var origin = context.origin();
        var random = context.random();
        var ground = world.getBlockState(origin.below());
        if (!OasisBlocks.nativeSoil(ground) && !ground.is(BlockTags.DIRT)) return false;
        if (!type.endsWith("_tree")) {
            if (!world.isEmptyBlock(origin) || !world.ensureCanWrite(origin)) return false;
            var state = OasisBlocks.get(type).defaultBlockState();
            if (!state.canSurvive(world,origin)) return false;
            if (type.equals("papyrus")) {
                int height = 1+random.nextInt(3);
                int planted = 0;
                while (planted < height && world.ensureCanWrite(origin.above(planted)) && world.isEmptyBlock(origin.above(planted))) planted++;
                for (int y=0;y<planted;y++) world.setBlock(origin.above(y),
                        state.setValue(OasisBlocks.Papyrus.TOP, y+1==planted),Block.UPDATE_CLIENTS);
                return planted>0;
            }
            return world.setBlock(origin, state, Block.UPDATE_CLIENTS);
        }
        boolean palm = type.equals("palm_tree");
        int height = palm ? 5 + random.nextInt(4) : 3 + random.nextInt(3);
        var plan = new LinkedHashMap<BlockPos, BlockState>();
        var trunk = OasisBlocks.get(palm ? "palm_log" : "deadwood_log").defaultBlockState();
        for (int i = 0; i < height; i++) plan.put(origin.above(i), !palm && random.nextInt(30)==0 ? trunk.setValue(OasisBlocks.OCCUPIED,true) : trunk);
        var top = origin.above(height - 1);
        if (palm) {
            var leaf = OasisBlocks.get("palm_leaves").defaultBlockState();
            plan.put(top.above(), leaf.setValue(LeavesBlock.DISTANCE, 1));
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int step = Math.abs(dx) + Math.abs(dz);
                    if (step == 0) continue;
                    var near = top.offset(dx, 0, dz);
                    plan.put(near, leaf.setValue(LeavesBlock.DISTANCE, step));
                    plan.put(near.above(), leaf.setValue(LeavesBlock.DISTANCE, step + 1));
                    if (step == 1) {
                        var outer = top.offset(dx * 2, 0, dz * 2);
                        plan.put(outer, leaf.setValue(LeavesBlock.DISTANCE, 2));
                        plan.put(outer.below(), leaf.setValue(LeavesBlock.DISTANCE, 3));
                        plan.put(outer.below().offset(dx, 0, dz), leaf.setValue(LeavesBlock.DISTANCE, 4));
                        if (random.nextInt(3) == 0) plan.put(near.below(),
                                OasisBlocks.get("date_block").defaultBlockState().setValue(CropBlock.AGE, random.nextInt(8)));
                    }
                }
            }
            var vine = OasisBlocks.get("ophidian_tongue").defaultBlockState();
            for (int i = height - 2; i >= 0; i--) {
                if (random.nextFloat() >= 0.25F) continue;
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    if (random.nextInt(8) != 0) continue;
                    var attached = vine.setValue(net.minecraft.world.level.block.VineBlock.getPropertyForFace(face.getOpposite()), true);
                    var start = origin.above(i).relative(face);
                    for (int n = 0; n <= Math.min(i, 4); n++) {
                        var part = start.below(n);
                        if (plan.containsKey(part) || !world.ensureCanWrite(part) || !world.isEmptyBlock(part)) break;
                        plan.put(part, attached);
                    }
                }
            }
        } else {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                if (random.nextBoolean()) {
                    var branch = top.below(random.nextInt(2)).relative(dir);
                    plan.put(branch, trunk.setValue(RotatedPillarBlock.AXIS, dir.getAxis()));
                    var twig = OasisBlocks.get("deadwood_branch").defaultBlockState()
                            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, dir.getOpposite());
                    plan.put(branch.relative(dir), twig);
                    if (random.nextBoolean()) {
                        plan.put(branch.above(), trunk);
                        plan.put(branch.above(2), OasisBlocks.get("dry_leaves").defaultBlockState().setValue(LeavesBlock.DISTANCE,1));
                    }
                }
            }
        }
        // 先检查完整树冠；越界或有遮挡时保留原方块，避免只生成半棵树。
        for (var pos : plan.keySet()) {
            if (world.isOutsideBuildHeight(pos) || !world.ensureCanWrite(pos)) return false;
            BlockState state = world.getBlockState(pos);
            if (!state.isAir() && !state.is(BlockTags.REPLACEABLE_BY_TREES) && !state.is(OasisBlocks.get("palm_sapling"))) return false;
        }
        plan.forEach((pos, state) -> world.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        return true;
    }
}
