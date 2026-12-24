package com.hp.sandbound;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.registries.DeferredRegister;

final class DesertStorage extends ChestBlock {
    static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "atum");
    static final Supplier<BlockEntityType<Container>> CHEST = TYPES.register("limestone_chest", () ->
            BlockEntityType.Builder.of(Container::new, OasisBlocks.get("limestone_chest")).build(null));
    static final Supplier<BlockEntityType<Container>> CRATE = TYPES.register("crate", () ->
            BlockEntityType.Builder.of(Container::new, OasisBlocks.get("palm_crate"), OasisBlocks.get("deadwood_crate")).build(null));

    private final boolean crate;

    DesertStorage(boolean crate) {
        super(crate ? Properties.copy(Blocks.CHEST) : Properties.copy(Blocks.CHEST)
                .strength(2.5F, 6).sound(SoundType.STONE).requiresCorrectToolForDrops(), () -> (crate ? CRATE : CHEST).get());
        this.crate = crate;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return crate ? state.setValue(TYPE, ChestType.SINGLE) : state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Container(pos, state);
    }

    static final class Container extends ChestBlockEntity {
        Container(BlockPos pos, BlockState state) {
            super((((DesertStorage) state.getBlock()).crate ? CRATE : CHEST).get(), pos, state);
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }
    }
}
