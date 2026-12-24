package com.hp.sandbound;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.Tags;

record Basin(BlockPos corner, int width, int length) {
    private static final int MAX = 9;
    private static final TagKey<Block> LIMESTONE = TagKey.create(Registries.BLOCK, new ResourceLocation("atum", "limestone_bricks"));

    static Basin find(ServerLevel level, BlockPos pos, Block filling) {
        if (!level.getBlockState(pos).is(filling)) return null;
        int west = run(level, pos, filling, Direction.WEST);
        int north = run(level, pos, filling, Direction.NORTH);
        int w = west + 1 + run(level, pos, filling, Direction.EAST);
        int l = north + 1 + run(level, pos, filling, Direction.SOUTH);
        if (w < 3 || l < 3 || w > MAX || l > MAX) return null;
        var basin = new Basin(pos.offset(-west, 0, -north), w, l);
        for (BlockPos block : basin.frame()) {
            var state = level.getBlockState(block);
            if (!state.is(Tags.Blocks.SANDSTONE) && !state.is(LIMESTONE)) return null;
        }
        for (BlockPos block : basin.inside()) {
            if (!level.getBlockState(block).is(filling)) return null;
        }
        return basin;
    }

    private static int run(ServerLevel level, BlockPos origin, Block filling, Direction direction) {
        int count = 0;
        while (count < MAX && level.getBlockState(origin.relative(direction, count + 1)).is(filling)) count++;
        return count;
    }

    BlockPos center() {
        return corner.offset(width / 2, 0, length / 2);
    }

    Iterable<BlockPos> inside() {
        return BlockPos.betweenClosed(corner, corner.offset(width - 1, 0, length - 1));
    }

    private java.util.List<BlockPos> frame() {
        var result = new java.util.ArrayList<BlockPos>();
        for (int x = -1; x <= width; x++) {
            for (int z = -1; z <= length; z++) {
                boolean edgeX = x == -1 || x == width;
                boolean edgeZ = z == -1 || z == length;
                result.add(corner.offset(x, -1, z));
                if (edgeX || edgeZ) result.add(corner.offset(x, 0, z));
                if (edgeX && edgeZ) {
                    result.add(corner.offset(x, 1, z));
                    result.add(corner.offset(x, 2, z));
                }
            }
        }
        return result;
    }

    // 未到访区块的普通高度查询只返回世界下限，先取到实际区块再读高度图。
    static int surface(ServerLevel level, Heightmap.Types type, BlockPos column) {
        return level.getChunkAt(column).getHeight(type, column.getX() & 15, column.getZ() & 15) + 1;
    }

    static Basin buildExit(ServerLevel level, BlockPos near) {
        if (!level.getWorldBorder().isWithinBounds(near.offset(-2,0,-2)) || !level.getWorldBorder().isWithinBounds(near.offset(2,0,2))) return null;
        int floor = Integer.MIN_VALUE;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockPos column = near.offset(x, 0, z);
                floor = Math.max(floor, surface(level, Heightmap.Types.WORLD_SURFACE, column));
            }
        }
        com.mojang.logging.LogUtils.getLogger().debug("Atum return portal survey in {} near {} found height {}",level.dimension().location(),near,floor);
        if (floor <= level.getMinBuildHeight() || floor + 4 >= level.getMaxBuildHeight()) return null;
        var basin = new Basin(new BlockPos(near.getX() - 1, floor + 1, near.getZ() - 1), 3, 3);
        for (BlockPos pos : BlockPos.betweenClosed(basin.corner.offset(-1, -1, -1), basin.corner.offset(3, 3, 3))) {
            if (!level.getBlockState(pos).isAir()) return null;
        }
        return basin.activate(level, true) ? basin : null;
    }

    boolean activate(ServerLevel level, boolean createFrame) {
        Map<BlockPos, BlockState> changes = new LinkedHashMap<>();
        if (createFrame) for (var pos : frame()) changes.put(pos, Blocks.SANDSTONE.defaultBlockState());
        for (var pos : inside()) changes.put(pos.immutable(), Sandbound.PORTAL.get().defaultBlockState());
        Map<BlockPos, BlockState> previous = new LinkedHashMap<>();
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (var change : changes.entrySet()) {
            BlockPos pos = change.getKey();
            if (level.getWorldBorder().isWithinBounds(pos)) {
                previous.put(pos, level.getBlockState(pos));
                if (level.setBlock(pos, change.getValue(), flags)) continue;
            }
            previous.forEach((p, state) -> level.setBlock(p, state, flags));
            return false;
        }
        return true;
    }
}
