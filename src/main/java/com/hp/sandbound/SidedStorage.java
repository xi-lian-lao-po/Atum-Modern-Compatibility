package com.hp.sandbound;

import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

abstract class SidedStorage extends RandomizableContainerBlockEntity implements WorldlyContainer {
    private final EnumMap<Direction, LazyOptional<IItemHandler>> sides = new EnumMap<>(Direction.class);

    SidedStorage(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction face) {
        if (!isRemoved() && face != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return sides.computeIfAbsent(face, side -> LazyOptional.of(() -> new SidedInvWrapper(this, side))).cast();
        }
        return super.getCapability(capability, face);
    }

    final void resetSides() {
        sides.values().forEach(LazyOptional::invalidate);
        sides.clear();
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        resetSides();
    }
}
