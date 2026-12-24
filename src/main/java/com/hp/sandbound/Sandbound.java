package com.hp.sandbound;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import com.hp.atumloader.OriginalArchive;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

@Mod(Sandbound.MOD_ID)
public final class Sandbound {
    public static final String MOD_ID = "atum_modern_compat";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, "atum");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, "atum");
    static final RegistryObject<BasinPortal> PORTAL = BLOCKS.register("portal", () ->
            new BasinPortal(Properties.of().noCollission().noOcclusion().noLootTable().lightLevel(state -> 11)
                    .strength(-1.0F, 3600000.0F).pushReaction(PushReaction.BLOCK)));

    public Sandbound() {
        var container = net.minecraftforge.fml.ModLoadingContext.get();
        var bus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        container.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER, DesertConfig.SPEC);
        if (ModList.get().isLoaded("atum")) {
            throw new IllegalStateException("Atum Modern Compatibility cannot run alongside an active Atum mod.");
        }
        boolean client = FMLEnvironment.dist.isClient();
        Map<String, byte[]> original;
        try {
            original = OriginalArchive.open(FMLPaths.MODSDIR.get(), client);
        } catch (IOException error) {
            throw new IllegalStateException(
                    "Atum Modern Compatibility requires the unmodified mods/" + OriginalArchive.NAME
                            + " from CurseForge file 3990329 on both sides. 请将指定原包放入客户端和服务端的 mods 根目录。", error);
        }
        TempleMobs.names(original.get("assets/atum/lang/en_us.json"));
        var assets = client ? LocalContent.assets(original) : Map.<String, byte[]>of();
        var data = LocalContent.serverData(original);
        var combined = LocalTags.load(original,data);
        bus.addListener((AddPackFindersEvent event) ->
                LocalPack.install(event, event.getPackType() == PackType.CLIENT_RESOURCES ? Map.of("atum",assets) : combined));
        LogUtils.getLogger().info("Atum Modern Compatibility verified Atum 2.2.12 as local resources. Loaded {} assets and {} data entries.",
                assets.size(), data.size());

        var scarab = ITEMS.register("scarab", Scarab::new);
        Masonry.BLOCKS.forEach((id, kind) -> {
            var block = BLOCKS.register(id, () -> block(id, kind));
            if (kind == Masonry.Kind.TORCH) {
                ITEMS.register(id, () -> DesertLights.item(id, block.get()));
            } else if (kind == Masonry.Kind.SIGN) {
                ITEMS.register(id, () -> new SignItem(new Item.Properties().stacksTo(16), block.get(), OasisBlocks.get(id.replace("_sign", "_wall_sign"))));
            } else if (kind == Masonry.Kind.SCAFFOLD) {
                ITEMS.register(id, () -> new PalmWork.ScaffoldItem(block.get()));
            } else if (Masonry.hasItem(kind)) {
                ITEMS.register(id, () -> new BlockItem(block.get(),new Item.Properties()) {
                    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
                        if (DisplayCase.NAMES.contains(id)) consumer.accept(DisplayRenderer.itemRenderer());
                        else if (id.equals("limestone_chest")) consumer.accept(StorageRenderer.itemRenderer());
                        else if (id.equals("sarcophagus")) consumer.accept(TempleRenderers.itemRenderer());
                    }
                });
            }
        });
        FieldSupplies.ITEMS.forEach((name, factory) -> ITEMS.register(name, factory));
        var features = DeferredRegister.create(Registries.FEATURE, "atum");
        DesertVegetation.TYPES.forEach(name -> features.register(name, () -> new DesertVegetation(name)));
        DesertTerrain.TYPES.forEach(name -> features.register(name, () -> new DesertTerrain(name)));
        features.register(bus);

        var spear = StormSpear.TYPE;
        DivineArrow.TYPES.register(bus);
        DesertLights.register(bus);
        var tomb = Sarcophagus.TOMB;
        DesertStorage.TYPES.register(bus);
        Workshop.register(bus);
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(DesertProcessing::brew));
        HeatWorks.register(bus);
        DesertMobs.register(bus, ITEMS);
        DesertFauna.register(bus, ITEMS);
        OasisVillager.register(bus, ITEMS);
        TempleMobs.register(bus, ITEMS);
        TempleProcessor.register(bus);
        Sandstorm.register(bus);
        DesertPatrol.register();
        DesertArrival.register();
        PyramidRelease.register();
        Talismans.register();
        CaravanWeapons.register();
        DisplayCase.TYPES.register(bus);
        TempleTrap.TYPES.register(bus);
        var wolfMenu = WolfGear.MENU;
        var camelMenu = CamelGear.MENU;
        TempleTrap.MENUS.register(bus);
        if (client) {
            container.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT, StormView.CONFIG);
            DesertClient.register(bus);
        }
        var tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
        tabs.register("building", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.atum"))
                .icon(() -> new net.minecraft.world.item.ItemStack(scarab.get())).displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get()))).build());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        tabs.register(bus);
    }

    static Block block(String id, Masonry.Kind kind) {
        Properties stone = Properties.copy(Blocks.STONE_BRICKS);
        return switch (kind) {
            case SARCOPHAGUS -> new Sarcophagus();
            case FACE -> new TempleLocks.Face(stone);
            case QUANDARY -> new TempleLocks(stone.strength(3, 1200));
            case TRAP -> new TempleTrap(id, stone);
            case DISPLAY -> new DisplayCase(Properties.copy(Blocks.GLASS).strength(1.5F).noOcclusion());
            case SIGN, WALL_SIGN -> PalmWork.sign(id, kind == Masonry.Kind.WALL_SIGN);
            case SCAFFOLD -> new PalmWork.Scaffold();
            case BRANCH -> new PalmWork.Branch(Properties.copy(Blocks.OAK_PLANKS).noOcclusion());
            case SUN_STONE -> new SunStone();
            case KILN -> new KilnBlock(Properties.copy(Blocks.FURNACE));
            case KILN_FRAME -> new KilnFakeBlock(stone);
            case GODFORGE -> new GodforgeBlock(Properties.copy(Blocks.BLAST_FURNACE));
            case GLASS_FURNACE -> new HeatWorks.GlassBlock();
            case STONE -> switch (id) {
                case "khnumite_block" -> new RotatedPillarBlock(stone);
                case "dirty_bone_block" -> new RotatedPillarBlock(Properties.copy(Blocks.BONE_BLOCK));
                case "limestone" -> new OasisBlocks.Limestone(stone);
                case "limestone_brick_cracked_brick", "limestone_brick_large", "limestone_brick_small", "limestone_brick_carved", "limestone_brick_chiseled" -> new TempleLocks.Brick(stone);
                default -> new Block(stone);
            };
            case SLAB -> new SlabBlock(stone);
            case STAIR -> new StairBlock(Blocks.STONE_BRICKS.defaultBlockState(), stone);
            case WALL -> new WallBlock(stone.forceSolidOn());
            case TILE -> new DesertGround.Tile(stone);
            case LINEN -> new Block(Properties.copy(Blocks.WHITE_WOOL));
            case CARPET -> new CarpetBlock(Properties.copy(Blocks.WHITE_CARPET));
            case SAND -> new DesertGround.Sand();
            case PATH -> new DesertGround.Path(id.equals("strange_sand_path") ? "sand" : "fertile_soil");
            case SAND_LAYER -> new DesertGround.Layer();
            case MARL -> new Block(Properties.copy(Blocks.CLAY));
            default -> OasisBlocks.create(id, kind);
        };
    }
}
