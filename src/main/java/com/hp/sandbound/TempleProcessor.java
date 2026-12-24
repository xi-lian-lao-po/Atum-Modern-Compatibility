package com.hp.sandbound;

import com.mojang.serialization.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

final class TempleProcessor extends StructureProcessor {
    static final MapCodec<TempleProcessor> CODEC = Codec.BOOL.fieldOf("pyramid").xmap(TempleProcessor::new, it -> it.pyramid);
    static final StructureProcessorType<TempleProcessor> TYPE = () -> CODEC.codec();
    private static final List<String> UNDEAD = List.of("bonestorm","forsaken","mummy","wraith");
    private final boolean pyramid;
    TempleProcessor(boolean pyramid) { this.pyramid = pyramid; }

    static void register(IEventBus bus) {
        var types = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, "atum");
        types.register("temple", () -> TYPE);
        types.register(bus);
    }

    @Override protected StructureProcessorType<?> getType() { return TYPE; }

    @Override public List<StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos origin, BlockPos pivot,
            List<StructureBlockInfo> local, List<StructureBlockInfo> placed, StructurePlaceSettings settings) {
        // 区块分别放置模板，随机数由同一结构原点和模板坐标决定，不能依赖区块先后顺序。
        return apply(level.getLevel().getSeed() ^ origin.asLong(),local,placed);
    }

    List<StructureBlockInfo> apply(long seed,List<StructureBlockInfo> local,List<StructureBlockInfo> placed) {
        var maze = pyramid ? new PyramidMaze(seed) : null;
        Map<BlockPos,String> traps = new HashMap<>();
        if (pyramid) {
            // 用模板坐标排序，让每个区块看到同样的机关排列，避免加载顺序改变复制结果。
            local.stream().filter(b->b.nbt()!=null && b.nbt().getString("AtumMarker").startsWith("Floor"))
                    .sorted(Comparator.comparingLong(b->b.pos().asLong())).forEach(b->{
                var random=new SplittableRandom(seed ^ Long.rotateLeft(b.pos().asLong(),23));
                if (!random.nextBoolean()) return;
                int range=switch(b.nbt().getString("AtumMarker")) {
                    case "FloorCopy" -> 2;
                    case "FloorBox","FloorSpace" -> 3;
                    default -> 0;
                };
                for(int step=1;step<=range;step++) for(var dir:Direction.Plane.HORIZONTAL) {
                    var existing=traps.get(b.pos().relative(dir,step));
                    if (existing!=null) {
                        traps.put(b.pos(),existing);
                        return;
                    }
                }
                traps.put(b.pos(), TempleTrap.NAMES.get(1+random.nextInt(4)));
            });
        }
        List<StructureBlockInfo> extra = new ArrayList<>();
        for (int i = 0; i < placed.size(); i++) {
            var entry = placed.get(i);
            var pos = local.get(i).pos();
            if (maze != null && (pos.getY() == 6 || pos.getY() == 7) && entry.state().isAir() && maze.wall(pos.getX(), pos.getZ())) {
                placed.set(i, new StructureBlockInfo(entry.pos(), sealed("limestone_brick_large"), null));
                continue;
            }
            if (entry.nbt() == null) continue;
            if (!entry.nbt().contains("AtumMarker")) {
                if (entry.state().is(Blocks.SPAWNER) && !pyramid) {
                    var data = entry.nbt().copy();
                    String mob = switch (new SplittableRandom(seed ^ pos.asLong()).nextInt(4)) {
                        case 0 -> "forsaken";
                        case 1 -> "stoneguard";
                        default -> "tarantula";
                    };
                    data.getCompound("SpawnData").put("entity", tile("atum:" + mob));
                    placed.set(i, new StructureBlockInfo(entry.pos(), entry.state(), data));
                }
                continue;
            }
            var name = entry.nbt().getString("AtumMarker");
            var random = new SplittableRandom(seed ^ Long.rotateLeft(pos.asLong(), 23));
            var at = entry.pos();
            BlockState state = Blocks.AIR.defaultBlockState();
            CompoundTag nbt = null;
            if (name.startsWith("Arrow") || name.startsWith("Floor")) {
                boolean floor = name.startsWith("Floor");
                boolean active = floor ? traps.containsKey(pos) : random.nextDouble()<0.30;
                if (!active) state = sealed(floor ? "limestone_brick_carved" : "limestone_brick_large");
                else {
                    Direction direction = floor ? Direction.UP : Direction.valueOf(name.substring(5).toUpperCase(Locale.ROOT));
                    String trap = floor ? traps.get(pos) : "arrow_trap";
                    state = block(trap).setValue(TempleTrap.FACING, direction);
                    nbt = tile("atum:trap");
                    nbt.putBoolean("InPyramid", true);
                }
            } else if (name.startsWith("Spawner")) {
                String mob = name.endsWith("Pair") ? UNDEAD.get(new SplittableRandom(seed).nextInt(UNDEAD.size()))
                        : name.equals("Spawner") && random.nextBoolean() ? List.of("brigand","nomad","barbarian").get(random.nextInt(3))
                        : UNDEAD.get(random.nextInt(UNDEAD.size()));
                state = Blocks.SPAWNER.defaultBlockState();
                nbt = tile("minecraft:mob_spawner");
                var spawn = new CompoundTag();
                spawn.put("entity", tile("atum:"+mob));
                nbt.put("SpawnData", spawn);
                nbt.putShort("Delay", (short)20);
                if (pyramid) {
                    var data=new CompoundTag();
                    data.putBoolean("AtumPyramid",true);
                    nbt.put("ForgeData",data);
                }
            } else if (name.equals("Crate") || name.equals("CrateChance")) {
                double chance=entry.nbt().contains("Chance")?entry.nbt().getDouble("Chance"):0.2;
                if (random.nextDouble()<chance) {
                    state=block("deadwood_crate");
                    nbt=tile("atum:crate");
                    nbt.putString("LootTable","atum:chests/crate");
                }
            } else if (name.equals("EntrancePuzzle")) {
                state = block("quandary_block").setValue(TempleLocks.SEALED, true).setValue(TempleLocks.FACE, Direction.SOUTH);
            } else if (name.equals("Door")) {
                state = block("limestone_door").setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
                extra.add(new StructureBlockInfo(at.above(), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), null));
            } else if (name.equals("NebuTorch") && random.nextInt(4) == 0) {
                state = block("nebu_torch_unlit");
            } else if (!Set.of("NebuTorch","Chest","Sarcophagus","GirafiSarcophagus","CrateChance").contains(name)) {
                throw new IllegalStateException("Unknown Atum marker " + name);
            }
            placed.set(i, new StructureBlockInfo(at, state, nbt));
        }
        placed.addAll(extra);
        return placed;
    }

    private static BlockState block(String path) { return OasisBlocks.get(path).defaultBlockState(); }
    private static BlockState sealed(String path) { return block(path).setValue(TempleLocks.SEALED, true); }
    private static CompoundTag tile(String id) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        return tag;
    }
}
