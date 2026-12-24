package com.hp.sandbound;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraftforge.common.*;

final class OasisBlocks {
    static ResourceLocation key(String name) {
        return new ResourceLocation("atum", name);
    }

    static Block get(String name) {
        return BuiltInRegistries.BLOCK.get(key(name));
    }

    static Block create(String id, Masonry.Kind kind) {
        boolean stone = id.startsWith("limestone");
        var material = stone ? BlockSetType.STONE : BlockSetType.OAK;
        var wood = Properties.copy(Blocks.OAK_PLANKS);
        return switch (kind) {
            case LOG -> id.equals("deadwood_log") ? new HostLog() : new Timber(id);
            case PLANK -> new Block(wood);
            case WOOD_SLAB -> new SlabBlock(wood);
            case WOOD_STAIR -> new StairBlock(Blocks.OAK_PLANKS.defaultBlockState(), wood);
            case FENCE -> new FenceBlock(wood);
            case GATE -> new FenceGateBlock(Properties.copy(Blocks.OAK_FENCE_GATE), WoodType.OAK);
            case DOOR -> new DoorBlock(Properties.copy(Blocks.OAK_DOOR), material);
            case HATCH -> new TrapDoorBlock(Properties.copy(Blocks.OAK_TRAPDOOR), material);
            case LADDER -> new LadderBlock(Properties.copy(Blocks.LADDER));
            case BUTTON -> new ButtonBlock(Properties.copy(stone ? Blocks.STONE_BUTTON : Blocks.OAK_BUTTON),material,stone ? 20 : 30,!stone);
            case PLATE -> new PressurePlateBlock(stone ? PressurePlateBlock.Sensitivity.MOBS : PressurePlateBlock.Sensitivity.EVERYTHING, Properties.copy(stone ? Blocks.STONE_PRESSURE_PLATE : Blocks.OAK_PRESSURE_PLATE),material);
            case PANE, CRYSTAL -> {
                boolean pane = kind == Masonry.Kind.PANE;
                var props = Properties.copy(pane ? Blocks.GLASS_PANE : Blocks.GLASS);
                int split = id.indexOf("_stained_");
                if (split == -1) yield pane ? new IronBarsBlock(props) : new GlassBlock(props);
                DyeColor color = DyeColor.byName(id.substring(0, split), DyeColor.WHITE);
                yield pane ? new StainedGlassPaneBlock(color, props) : new StainedGlassBlock(color, props);
            }
            case ORE -> switch (id) {
                case "redstone_ore" -> new RedStoneOreBlock(Properties.copy(Blocks.REDSTONE_ORE));
                case "diamond_ore", "emerald_ore" -> new DropExperienceBlock(Properties.copy(Blocks.DIAMOND_ORE), UniformInt.of(3, 7));
                case "coal_ore" -> new DropExperienceBlock(Properties.copy(Blocks.COAL_ORE), UniformInt.of(0, 2));
                case "lapis_ore" -> new DropExperienceBlock(Properties.copy(Blocks.LAPIS_ORE), UniformInt.of(2, 5));
                default -> new Block(Properties.copy(Blocks.IRON_ORE));
            };
            case GRAVEL -> new SandBlock(0xc9bb94, Properties.copy(Blocks.GRAVEL));
            case CHAIN -> new ChainBlock(Properties.copy(Blocks.CHAIN));
            case LANTERN -> new LanternBlock(Properties.copy(Blocks.LANTERN));
            case TORCH, WALL_TORCH -> DesertLights.torch(id, kind == Masonry.Kind.WALL_TORCH);
            case STORAGE -> new DesertStorage(id.endsWith("_crate"));
            case BALE -> new HayBlock(Properties.copy(Blocks.HAY_BLOCK));
            case POT -> new FlowerPotBlock(get("palm_sapling"), Properties.copy(Blocks.FLOWER_POT));
            case PAPYRUS -> new Papyrus();
            case DOUBLE_GRASS -> new DoublePlantBlock(Properties.copy(Blocks.TALL_GRASS)) {
                @Override
                protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
                    return nativeSoil(soil) || super.mayPlaceOn(soil, level, pos);
                }
            };
            case LEAVES -> new LeavesBlock(Properties.copy(Blocks.OAK_LEAVES));
            case PALM -> new SaplingBlock(new AbstractTreeGrower() {
                @Override protected ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource rng, boolean bees) {
                    return ResourceKey.create(Registries.CONFIGURED_FEATURE, key("palm_tree"));
                }
            },
                    Properties.copy(Blocks.OAK_SAPLING)) {
                @Override
                protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
                    return nativeSoil(soil) || super.mayPlaceOn(soil, level, pos);
                }
            };
            case GRASS -> new TallGrassBlock(Properties.copy(Blocks.GRASS)) {
                @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
                    return false;
                }
                @Override
                protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
                    return nativeSoil(soil) || super.mayPlaceOn(soil, level, pos);
                }
            };
            case SOIL -> new FertileSoil();
            case FIELD -> new AlluvialField();
            case CROP -> new CropBlock(Properties.copy(Blocks.WHEAT)) {
                @Override
                protected ItemLike getBaseSeedId() {
                    return BuiltInRegistries.ITEM.get(key(id.equals("flax_block") ? "flax_seeds" : "emmer_seeds"));
                }
            };
            case DATE -> new HangingDates();
            case FLOWER -> new AnputFingers();
            case VINE -> new FloweringVine();
            case WORKSHOP -> id.equals("limestone_furnace") ? new Workshop.Furnace() : new HandMill(id.equals("spinning_wheel"));
            default -> throw new IllegalArgumentException(id);
        };
    }

    private static final class FertileSoil extends Block implements BonemealableBlock {
        private static final ResourceKey<net.minecraft.world.level.biome.Biome> OASIS =
                ResourceKey.create(Registries.BIOME, key("oasis"));

        FertileSoil() {
            super(Properties.copy(Blocks.DIRT).randomTicks());
        }

        // 水源范围是横向六格、下方一格到上方四格。先过滤没有水的区块段。
        private static boolean watered(ServerLevel level, BlockPos pos) {
            int x0 = pos.getX() - 6, z0 = pos.getZ() - 6;
            int y0 = Math.max(level.getMinBuildHeight(), pos.getY() - 1);
            int y1 = Math.min(level.getMaxBuildHeight() - 1, pos.getY() + 4);
            for (int x = x0; x <= x0 + 12; x = (x | 15) + 1) {
                for (int z = z0; z <= z0 + 12; z = (z | 15) + 1) {
                    var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                    if (chunk == null) continue;
                    for (int y = y0; y <= y1; y = (y | 15) + 1) {
                        var section = chunk.getSection(chunk.getSectionIndex(y));
                        if (!section.maybeHas(s -> s.getFluidState().is(net.minecraft.tags.FluidTags.WATER))) continue;
                        for (int iy = y; iy <= Math.min(y | 15, y1); iy++)
                            for (int iz = z; iz <= Math.min(z | 15, z0 + 12); iz++)
                                for (int ix = x; ix <= Math.min(x | 15, x0 + 12); ix++)
                                    if (section.getFluidState(ix & 15, iy & 15, iz & 15).is(net.minecraft.tags.FluidTags.WATER)) return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.isAreaLoaded(pos, 7)) return;
            if (!watered(level, pos)) {
                if (!level.getBiome(pos).is(OASIS)) level.setBlock(pos, get("sand").defaultBlockState(), UPDATE_CLIENTS);
                return;
            }
            var top = pos.above();
            if (Block.isFaceFull(level.getBlockState(top).getShape(level, top), Direction.DOWN)) {
                if (random.nextBoolean()) level.setBlock(pos, get("sand").defaultBlockState(), UPDATE_CLIENTS);
                return;
            }
            if (level.getMaxLocalRawBrightness(top) < 9) return;
            for (int i = 0; i < 4; i++) {
                var target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                if (!level.getBlockState(target).is(get("sand"))) continue;
                var air = target.above();
                if (level.getMaxLocalRawBrightness(air) >= 4 && level.getBlockState(air).getLightBlock(level, air) <= 2
                        && watered(level, target)) level.setBlockAndUpdate(target, state);
            }
        }

        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) { return level.isEmptyBlock(pos.above()); }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            var grass = get("oasis_grass").defaultBlockState();
            for (int i = 0; i < 36; i++) {
                var target = pos.above();
                for (int step = 0; step < i / 16; step++) {
                    target = target.offset(random.nextInt(3) - 1, (random.nextInt(3) - 1) * random.nextInt(3) / 2, random.nextInt(3) - 1);
                    if (!level.getBlockState(target.below()).is(this) || !level.isEmptyBlock(target)) break;
                }
                if (level.getBlockState(target.below()).is(this) && level.isEmptyBlock(target) && grass.canSurvive(level, target))
                    level.setBlockAndUpdate(target, grass);
            }
        }

        @Override
        public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
            if (DesertGround.flatten(context, action)) return get("fertile_soil_path").defaultBlockState();
            if (action == ToolActions.HOE_TILL && context.getClickedFace() != Direction.DOWN
                    && context.getLevel().getBlockState(context.getClickedPos().above()).isAir()) {
                return get("fertile_soil_tilled").defaultBlockState().setValue(AlluvialField.BLESSED,
                        context.getItemInHand().getItem() instanceof OsirisBlessingItem);
            }
            return super.getToolModifiedState(state, context, action, simulate);
        }
    }

    private static final class FloweringVine extends VineBlock {
        private static final net.minecraft.world.level.block.state.properties.BooleanProperty FLOWERS =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("flowers");
        FloweringVine() {
            super(Properties.copy(Blocks.VINE));
            registerDefaultState(defaultBlockState().setValue(FLOWERS, false));
        }
        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FLOWERS);
        }
        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            super.randomTick(state, level, pos, random);
            var current = level.getBlockState(pos);
            if (current.is(this) && !current.getValue(FLOWERS) && random.nextFloat() < 0.03F)
                level.setBlock(pos, current.setValue(FLOWERS, true), UPDATE_CLIENTS);
        }
        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (level.isClientSide() || !state.getValue(FLOWERS) || !(entity instanceof net.minecraft.world.entity.LivingEntity living)
                    || living instanceof net.minecraft.world.entity.player.Player player && player.isCreative()) return;
            living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 35));
        }
    }

    static boolean nativeSoil(BlockState soil) {
        return soil.is(get("sand")) || soil.is(get("fertile_soil")) || soil.is(get("marl")) || soil.is(get("limestone_cracked"));
    }

    static final BooleanProperty OCCUPIED = BooleanProperty.create("contains_scarab");

    static final class Limestone extends Block {
        Limestone(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(OCCUPIED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(OCCUPIED);
        }
        @Override public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.world.item.ItemStack tool, boolean xp) {
            super.spawnAfterBreak(state,level,pos,tool,xp);
            ScarabEntity.release(state,level,pos,tool);
        }
    }

    private static final class HostLog extends Timber {
        HostLog() {
            super("deadwood_log");
            registerDefaultState(defaultBlockState().setValue(OCCUPIED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(OCCUPIED);
        }
        @Override public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.world.item.ItemStack tool, boolean xp) {
            super.spawnAfterBreak(state,level,pos,tool,xp);
            ScarabEntity.release(state,level,pos,tool);
        }
    }

    private static class Timber extends RotatedPillarBlock {
        private final String id;
        Timber(String id) {
            super(Properties.copy(Blocks.OAK_LOG));
            this.id = id;
        }

        @Override
        public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
            if (action == ToolActions.AXE_STRIP && !id.startsWith("stripped_")) {
                return get("stripped_" + id).defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
            return super.getToolModifiedState(state, context, action, simulate);
        }
    }

    private static final class AlluvialField extends FarmBlock {
        static final BooleanProperty BLESSED=BooleanProperty.create("blessed");
        AlluvialField() {
            super(Properties.copy(Blocks.FARMLAND));
            registerDefaultState(defaultBlockState().setValue(BLESSED,false));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BLESSED);
        }

        private void restore(Level level, BlockPos pos, BlockState state) {
            level.setBlockAndUpdate(pos, pushEntitiesUp(state, get("fertile_soil").defaultBlockState(), level, pos));
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.canSurvive(level, pos)) restore(level, pos, state);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(BLESSED)) {
                var crop = level.getBlockState(pos.above());
                if (crop.is(BlockTags.CROPS) && crop.isRandomlyTicking()) crop.randomTick(level,pos.above(),random);
            }
            boolean wet = level.isRainingAt(pos.above()) || FarmlandWaterManager.hasBlockWaterTicket(level, pos);
            for (BlockPos sample : BlockPos.betweenClosed(pos.offset(-6, 0, -6), pos.offset(6, 1, 6))) {
                if (wet) break;
                wet = state.canBeHydrated(level, pos, level.getFluidState(sample), sample);
            }
            int moisture = state.getValue(MOISTURE);
            if (!wet && moisture == 0) {
                if (!level.getBlockState(pos.above()).is(BlockTags.MAINTAINS_FARMLAND)) restore(level, pos, state);
            } else if (!wet || moisture < 7) {
                level.setBlock(pos, state.setValue(MOISTURE, wet ? 7 : moisture - 1), UPDATE_CLIENTS);
            }
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
            if (!level.isClientSide() && net.minecraftforge.common.ForgeHooks.onFarmlandTrample(level, pos, get("fertile_soil").defaultBlockState(), distance, entity)) {
                restore(level, pos, state);
            }
            entity.causeFallDamage(distance, 1.0F, entity.damageSources().fall());
        }
    }

    static final class Papyrus extends SugarCaneBlock {
        static final BooleanProperty TOP = BooleanProperty.create("top");

        Papyrus() {
            super(Properties.copy(Blocks.SUGAR_CANE));
            registerDefaultState(defaultBlockState().setValue(TOP, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TOP);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockPos ground = pos.below();
            var soil = level.getBlockState(ground);
            if (soil.is(this)) return true;
            if (!soil.is(get("fertile_soil")) && !soil.is(get("fertile_soil_tilled")) && !soil.is(get("sand"))) return false;
            for (var side : Direction.Plane.HORIZONTAL) {
                if (level.getFluidState(ground.relative(side)).is(net.minecraft.tags.FluidTags.WATER)) return true;
            }
            return false;
        }

        @Override
        public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos neighbor) {
            return super.updateShape(state, side, other, level, pos, neighbor).setValue(TOP, !level.getBlockState(pos.above()).is(this));
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            super.randomTick(state, level, pos, random);
            if (level.getBlockState(pos.above()).is(this) && level.getBlockState(pos).is(this)) {
                level.setBlock(pos, level.getBlockState(pos).setValue(TOP, false), UPDATE_CLIENTS);
            }
        }
    }

    private static final class AnputFingers extends BeetrootBlock {
        AnputFingers() { super(Properties.copy(Blocks.BEETROOTS)); }
        @Override protected ItemLike getBaseSeedId() {
            return BuiltInRegistries.ITEM.get(key("anputs_fingers_spores"));
        }
        @Override protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
            return soil.is(get("sand"));
        }
        @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).is(get("sand")) && level.getBrightness(LightLayer.SKY, pos) < 14;
        }
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) { return false; }
        @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state) { return false; }
        @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
            if (!isMaxAge(state) && net.minecraftforge.common.ForgeHooks.onCropsGrowPre(level,pos,state,random.nextInt(8)==0)) {
                level.setBlock(pos,getStateForAge(getAge(state)+1),UPDATE_CLIENTS);
                net.minecraftforge.common.ForgeHooks.onCropsGrowPost(level,pos,state);
            }
        }
        @Override public void entityInside(BlockState state,Level level,BlockPos pos,Entity entity) {
            if (!(entity instanceof net.minecraft.server.level.ServerPlayer player) || player.isSpectator()) return;
            var food=player.getFoodData();
            if (food.getFoodLevel()<=0) return;
            var tag=player.getPersistentData();
            long now=level.getGameTime();
            if (tag.getLong("AtumFingersUntil")>now && tag.getLong("AtumFingersUntil")<=now+35) return;
            food.setFoodLevel(food.getFoodLevel()-1);
            food.setSaturation(Math.min(food.getFoodLevel(),food.getSaturationLevel()));
            tag.putLong("AtumFingersUntil",now+35);
        }
    }

    private static final class HangingDates extends CropBlock {
        HangingDates() {
            super(Properties.copy(Blocks.WHEAT));
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.above()).is(BlockTags.LEAVES);
        }

        @Override
        protected ItemLike getBaseSeedId() {
            return BuiltInRegistries.ITEM.get(key("date"));
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int age = getAge(state);
            if (age < MAX_AGE && net.minecraftforge.common.ForgeHooks.onCropsGrowPre(level,pos,state,random.nextFloat()<0.12F)) {
                level.setBlock(pos,getStateForAge(age+1),UPDATE_CLIENTS);
                net.minecraftforge.common.ForgeHooks.onCropsGrowPost(level,pos,state);
            }
        }

        @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                net.minecraft.world.phys.shapes.CollisionContext hit) {
            return getAge(state)==0 ? Block.box(7,10,7,9,16,9) : Block.box(5,2,5,11,16,11);
        }

        @Override public net.minecraft.world.InteractionResult use(BlockState state, Level level, BlockPos pos,
                net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            if (!isMaxAge(state)) return net.minecraft.world.InteractionResult.PASS;
            if (!level.isClientSide && level.setBlockAndUpdate(pos, getStateForAge(0)))
                Block.dropResources(state,level,pos);
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
