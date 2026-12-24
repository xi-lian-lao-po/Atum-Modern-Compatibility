package com.hp.sandbound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class PortalLinks extends SavedData {
    private final Map<BlockPos, BlockPos> outward = new HashMap<>();
    private final Map<BlockPos, BlockPos> inward = new HashMap<>();

    private static PortalLinks load(CompoundTag tag) {
        PortalLinks links = new PortalLinks();
        long[] positions = tag.getLongArray("Pairs");
        for (int i = 0; i + 1 < positions.length; i += 2) {
            links.connect(BlockPos.of(positions[i]), BlockPos.of(positions[i + 1]));
        }
        return links;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var positions = new ArrayList<Long>();
        outward.forEach((a, b) -> {
            positions.add(a.asLong());
            positions.add(b.asLong());
        });
        tag.putLongArray("Pairs", positions);
        return tag;
    }

    private void connect(BlockPos from, BlockPos to) {
        BlockPos oldTo = outward.remove(from);
        BlockPos oldFrom = inward.remove(to);
        if (oldTo != null) inward.remove(oldTo);
        if (oldFrom != null) outward.remove(oldFrom);
        outward.put(from, to);
        inward.put(to, from);
    }

    static Basin destination(ServerLevel target, BlockPos center) {
        var links = target.getServer().overworld().getDataStorage().computeIfAbsent(PortalLinks::load, PortalLinks::new, Sandbound.MOD_ID + "_basins");
        boolean entering = target.dimension() == BasinPortal.ATUM;
        BlockPos other = (entering ? links.outward : links.inward).get(center);
        if (other != null) {
            if (!target.getWorldBorder().isWithinBounds(other)) return null;
            var basin = Basin.find(target, other, Sandbound.PORTAL.get());
            if (basin != null) return basin;
        }
        Basin exit = Basin.buildExit(target, center);
        if (exit != null) {
            if (entering) links.connect(center, exit.center());
            else links.connect(exit.center(), center);
            links.setDirty();
        }
        return exit;
    }
}
