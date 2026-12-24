package com.hp.sandbound;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 按存档中的注册名区分材质和形状，避免将阶梯、墙或半砖当成普通方块。
final class Masonry {
    static final List<String> GODS = List.of("anput", "anubis", "atem", "geb", "horus", "isis", "montu", "nepthys",
            "nuit", "osiris", "ptah", "ra", "seth", "shu", "tefnut");

    enum Kind { QUANDARY, SARCOPHAGUS, FACE, PATH, SAND_LAYER, TRAP, DISPLAY, SIGN, WALL_SIGN, SCAFFOLD, BRANCH, SUN_STONE, KILN, KILN_FRAME, GODFORGE, GLASS_FURNACE, STORAGE, BALE, POT, DOUBLE_GRASS, PAPYRUS, STONE, STAIR, SLAB, WALL, TILE, LINEN, CARPET, SAND, MARL,
        LOG, PLANK, WOOD_STAIR, WOOD_SLAB, FENCE, GATE, BUTTON, PLATE, DOOR, HATCH, LADDER,
        CRYSTAL, PANE, ORE, GRAVEL, SOIL, FIELD, CROP, GRASS, PALM, LEAVES, DATE, WORKSHOP, FLOWER, VINE, CHAIN, LANTERN, TORCH, WALL_TORCH
    }

    static final Map<String, Kind> BLOCKS = definitions();

    static boolean hasItem(Kind kind) {
        return kind != Kind.PATH && kind != Kind.WALL_SIGN && kind != Kind.SUN_STONE && kind != Kind.KILN_FRAME && kind != Kind.POT && kind != Kind.PAPYRUS && kind != Kind.FLOWER && kind != Kind.WALL_TORCH && kind != Kind.CROP && kind != Kind.DATE && kind != Kind.FIELD;
    }

    private static Map<String, Kind> definitions() {
        var blocks = new LinkedHashMap<String, Kind>();
        blocks.put("sand", Kind.SAND);
        blocks.put("marl", Kind.MARL);
        for (String name : List.of("limestone", "limestone_cracked", "limestone_brick_cracked_brick",
                "limestone_brick_small", "limestone_brick_large", "limestone_brick_chiseled", "limestone_brick_carved")) {
            blocks.put(name, Kind.STONE);
            String variant = name.replace("limestone_brick_", "").replace("limestone_", "");
            String base = "limestone".equals(variant) ? "limestone" : "limestone_" + variant;
            blocks.put(base + "_slab", Kind.SLAB);
            blocks.put(("limestone".equals(variant) ? "smooth" : variant) + "_stairs", Kind.STAIR);
            blocks.put((variant.equals("cracked") ? base : variant) + "_wall", Kind.WALL);
        }
        for (String stone : List.of("alabaster", "porphyry")) {
            blocks.put(stone, Kind.STONE);
            for (String style : List.of("smooth", "polished", "tiled", "carved", "pillar")) {
                blocks.put(stone + "_brick_" + style, Kind.STONE);
                blocks.put(stone + "_" + style + "_slab", Kind.SLAB);
                blocks.put(stone + "_" + style + "_stairs", Kind.STAIR);
                blocks.put(stone + "_" + style + "_wall", Kind.WALL);
            }
        }
        for (String color : List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")) {
            blocks.put("ceramic_" + color, Kind.STONE);
            blocks.put("ceramic_stairs_" + color, Kind.STAIR);
            blocks.put("ceramic_slab_" + color, Kind.SLAB);
            blocks.put("ceramic_wall_" + color, Kind.WALL);
            blocks.put("ceramic_tile_" + color, Kind.TILE);
            blocks.put("linen_" + color, Kind.LINEN);
            blocks.put("linen_carpet_" + color, Kind.CARPET);
        }
        for (String wood : List.of("deadwood", "palm")) {
            for (String suffix : List.of("_wood", "_log")) {
                blocks.put("stripped_" + wood + suffix, Kind.LOG);
                blocks.put(wood + suffix, Kind.LOG);
            }
            blocks.put(wood + "_sign", Kind.SIGN);
            blocks.put(wood + "_wall_sign", Kind.WALL_SIGN);
            blocks.put(wood + "_scaffolding", Kind.SCAFFOLD);
            blocks.put(wood + "_planks", Kind.PLANK);
            blocks.put(wood + "_stairs", Kind.WOOD_STAIR);
            blocks.put(wood + "_slab", Kind.WOOD_SLAB);
            blocks.put(wood + "_fence", Kind.FENCE);
            blocks.put(wood + "_fence_gate", Kind.GATE);
            blocks.put(wood + "_hatch", Kind.HATCH);
            blocks.put(wood + "_ladder", Kind.LADDER);
        }
        for (String material : List.of("palm", "deadwood", "limestone")) {
            blocks.put(material + "_door", Kind.DOOR);
            blocks.put(material + "_button", Kind.BUTTON);
            blocks.put(material + "_pressure_plate", Kind.PLATE);
        }
        for (String style : List.of("cracked", "brick_carved", "brick_cracked_brick", "brick_large", "brick_small", "brick_chiseled")) {
            blocks.put("limestone_" + style + "_door", Kind.DOOR);
        }
        for (String frame : List.of("", "palm_framed_", "deadwood_framed_")) {
            for (String dye : List.of("", "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                    "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")) {
                String glass = (dye.isEmpty() ? "" : dye + "_stained_") + frame + "crystal_glass";
                blocks.put(glass, Kind.CRYSTAL);
                blocks.put(glass + "_pane", Kind.PANE);
            }
        }
        for (String ore : List.of("coal", "lapis", "diamond", "emerald", "gold", "iron", "redstone", "bone", "nebu")) {
            blocks.put(ore + "_ore", Kind.ORE);
        }
        for (String id : List.of("dirty_bone_block", "nebu_block", "khnumite_block", "khnumite_raw")) blocks.put(id, Kind.STONE);
        blocks.put("dirty_bone_slab", Kind.SLAB);
        blocks.put("limestone_gravel", Kind.GRAVEL);
        blocks.put("bone_ladder", Kind.LADDER);
        blocks.put("nebu_chain", Kind.CHAIN);
        blocks.put("nebu_lantern", Kind.LANTERN);
        for (String id : List.of("palm", "deadwood", "limestone", "bone", "nebu")) {
            blocks.put(id + "_torch", Kind.TORCH);
            blocks.put("wall_" + id + "_torch", Kind.WALL_TORCH);
            blocks.put(id + "_torch_unlit", Kind.TORCH);
            blocks.put("wall_" + id + "_torch_unlit", Kind.WALL_TORCH);
        }
        for (String god : GODS) {
            blocks.put(god + "_godforged_block", Kind.STONE);
            blocks.put("torch_of_" + god, Kind.TORCH);
            blocks.put("wall_torch_of_" + god, Kind.WALL_TORCH);
            blocks.put("lantern_of_" + god, Kind.LANTERN);
        }
        blocks.put("sand_layer", Kind.SAND_LAYER);
        blocks.put("strange_sand_path", Kind.PATH);
        blocks.put("fertile_soil_path", Kind.PATH);
        blocks.put("dry_leaves", Kind.LEAVES);
        blocks.put("fertile_soil", Kind.SOIL);
        blocks.put("fertile_soil_tilled", Kind.FIELD);
        blocks.put("flax_block", Kind.CROP);
        blocks.put("emmer_wheat", Kind.CROP);
        blocks.put("date_block", Kind.DATE);
        blocks.put("palm_sapling", Kind.PALM);
        blocks.put("palm_leaves", Kind.LEAVES);
        for (String id : List.of("oasis_grass", "dry_grass", "shrub", "weed")) blocks.put(id, Kind.GRASS);
        blocks.put("anputs_fingers", Kind.FLOWER);
        blocks.put("ophidian_tongue", Kind.VINE);
        for (String id : List.of("quern", "spinning_wheel", "limestone_furnace")) blocks.put(id, Kind.WORKSHOP);
        for (String name : List.of("limestone_chest", "deadwood_crate", "palm_crate")) blocks.put(name, Kind.STORAGE);
        blocks.put("godforged_block", Kind.STONE);
        blocks.put("relic_ore", Kind.ORE);
        blocks.put("ra_stone", Kind.SUN_STONE);
        blocks.put("kiln", Kind.KILN);
        blocks.put("kiln_fake", Kind.KILN_FRAME);
        blocks.put("godforge", Kind.GODFORGE);
        blocks.put("glassblower_furnace", Kind.GLASS_FURNACE);
        blocks.put("quandary_block", Kind.QUANDARY);
        blocks.put("sarcophagus", Kind.SARCOPHAGUS);
        blocks.put("khnumite_face", Kind.FACE);
        TempleTrap.NAMES.forEach(name -> blocks.put(name, Kind.TRAP));
        DisplayCase.NAMES.forEach(name -> blocks.put(name, Kind.DISPLAY));
        blocks.put("deadwood_branch", Kind.BRANCH);
        blocks.put("emmer_block", Kind.BALE);
        blocks.put("potted_palm_sapling", Kind.POT);
        blocks.put("tall_dry_grass", Kind.DOUBLE_GRASS);
        blocks.put("papyrus", Kind.PAPYRUS);
        return Collections.unmodifiableMap(blocks);
    }
}
