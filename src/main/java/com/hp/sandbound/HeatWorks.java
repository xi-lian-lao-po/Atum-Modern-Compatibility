package com.hp.sandbound;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;

final class HeatWorks {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "atum");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "atum");
    static final Supplier<BlockEntityType<KilnBlockEntity>> KILN = ENTITIES.register("kiln", () ->
            BlockEntityType.Builder.of(HeatWorks::kiln, OasisBlocks.get("kiln"), OasisBlocks.get("kiln_fake")).build(null));
    static final Supplier<BlockEntityType<GodforgeBlockEntity>> GODFORGE = ENTITIES.register("godforge", () ->
            BlockEntityType.Builder.of(HeatWorks::forge, OasisBlocks.get("godforge")).build(null));
    static final Supplier<BlockEntityType<GlassFurnace>> GLASS = ENTITIES.register("glassblower_furnace", () ->
            BlockEntityType.Builder.of(GlassFurnace::new, OasisBlocks.get("glassblower_furnace")).build(null));
    static final Supplier<MenuType<KilnMenu>> KILN_MENU = MENUS.register("kiln", () ->
            IForgeMenuType.create((id, inv, buf) -> new KilnMenu(id, inv, buf.readBlockPos())));
    static final Supplier<MenuType<GodforgeMenu>> FORGE_MENU = MENUS.register("godforge", () ->
            IForgeMenuType.create((id, inv, buf) -> new GodforgeMenu(id, inv, buf.readBlockPos())));

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private static KilnBlockEntity kiln(BlockPos pos, BlockState state) {
        return new KilnBlockEntity(KILN.get(), pos, state);
    }

    private static GodforgeBlockEntity forge(BlockPos pos, BlockState state) {
        return new GodforgeBlockEntity(GODFORGE.get(), pos, state);
    }

    static Item shard(God god) {
        return BuiltInRegistries.ITEM.get(OasisBlocks.key(god.getSerializedName() + "_godshard"));
    }

    static God deity(ItemStack stack) {
        return stack.getItem() instanceof IArtifact artifact ? artifact.getGod() : null;
    }

    static final class GlassBlock extends FurnaceBlock {
        GlassBlock() {
            super(Properties.copy(Blocks.FURNACE));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GlassFurnace(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() ? null : createTickerHelper(type, GLASS.get(), GlassFurnace::tick);
        }

        @Override
        protected void openContainer(Level level, BlockPos pos, Player player) {
            if (level.getBlockEntity(pos) instanceof GlassFurnace furnace) player.openMenu(furnace);
        }
    }

    static final class GlassFurnace extends AbstractFurnaceBlockEntity {
        private final RecipeManager.CachedCheck<net.minecraft.world.Container, SmeltingRecipe> recipes = RecipeManager.createCheck(RecipeType.SMELTING);

        GlassFurnace(BlockPos pos, BlockState state) {
            super(GLASS.get(), pos, state, RecipeType.SMELTING);
        }

        static void tick(Level level, BlockPos pos, BlockState state, GlassFurnace furnace) {
            // 只调整玻璃配方的总时长，燃料、经验和桶的返还由当前版本熔炉统一处理。
            if (!furnace.items.get(0).isEmpty() && furnace.dataAccess.get(DATA_COOKING_PROGRESS) == 0) {
                var input = new net.minecraft.world.SimpleContainer(furnace.items.get(0));
                furnace.recipes.getRecipeFor(input, level).ifPresent(holder -> {
                    var recipe = holder;
                    var result = recipe.assemble(input, level.registryAccess());
                    int time = recipe.getCookingTime();
                    if (result.is(Tags.Items.GLASS)) time /= 4;
                    furnace.dataAccess.set(DATA_COOKING_TOTAL_TIME, Math.max(1, time));
                });
            }
            AbstractFurnaceBlockEntity.serverTick(level, pos, state, furnace);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.atum.glassblower_furnace");
        }

        @Override
        protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
            return new FurnaceMenu(containerId, inventory, this, dataAccess);
        }
    }
}
