package com.hp.sandbound;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

final class Workshop {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "atum");
    static final Supplier<BlockEntityType<StoneFurnace>> FURNACE = ENTITIES.register("limestone_furnace",
            () -> BlockEntityType.Builder.of(StoneFurnace::new, OasisBlocks.get("limestone_furnace")).build(null));
    static final Supplier<BlockEntityType<HandMill.InventoryBlock>> MILL = ENTITIES.register("quern",
            () -> BlockEntityType.Builder.of(HandMill.InventoryBlock::new, OasisBlocks.get("quern")).build(null));
    static final Supplier<BlockEntityType<HandMill.InventoryBlock>> WHEEL = ENTITIES.register("spinning_wheel",
            () -> BlockEntityType.Builder.of(HandMill.InventoryBlock::new, OasisBlocks.get("spinning_wheel")).build(null));

    static final Map<String, MillRecipe.Serializer> SERIALIZERS = Map.of(
            "quern", new MillRecipe.Serializer("quern"),
            "spinning_wheel", new MillRecipe.Serializer("spinning_wheel"));

    static void register(IEventBus bus) {
        var types = DeferredRegister.create(Registries.RECIPE_TYPE, "atum");
        var serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "atum");
        SERIALIZERS.forEach((name, serializer) -> {
            types.register(name, () -> serializer.type);
            serializers.register(name, () -> serializer);
        });
        types.register("kiln", () -> KilnRecipe.TYPE);
        serializers.register("map_extending_scroll", () -> ScrollRecipe.SERIALIZER);
        serializers.register("kiln", () -> KilnRecipe.SERIALIZER);
        types.register(bus);
        serializers.register(bus);
        ENTITIES.register(bus);
    }

    static final class Furnace extends FurnaceBlock {
        Furnace() {
            super(Properties.copy(Blocks.FURNACE));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new StoneFurnace(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return createFurnaceTicker(level, type, FURNACE.get());
        }

        @Override
        protected void openContainer(Level level, BlockPos pos, Player player) {
            if (level.getBlockEntity(pos) instanceof StoneFurnace furnace) player.openMenu(furnace);
        }
    }

    static final class StoneFurnace extends AbstractFurnaceBlockEntity {
        StoneFurnace(BlockPos pos, BlockState state) {
            super(FURNACE.get(), pos, state, RecipeType.SMELTING);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.atum.limestone_furnace");
        }

        @Override
        protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
            return new FurnaceMenu(containerId, inventory, this, dataAccess);
        }
    }
}
