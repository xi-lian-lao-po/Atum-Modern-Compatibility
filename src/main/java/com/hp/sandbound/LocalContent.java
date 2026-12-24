package com.hp.sandbound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

final class LocalContent {
    static final Map<String, Integer> MOB_SKINS = Map.ofEntries(Map.entry("mummy",1), Map.entry("barbarian",8),
            Map.entry("brigand",8), Map.entry("nomad",7), Map.entry("stoneguard",9), Map.entry("stonewarden",2),
            Map.entry("bandit_warlord",8), Map.entry("sergeant",1), Map.entry("assassin",1), Map.entry("tarantula",1),
            Map.entry("wraith",1), Map.entry("bonestorm",1), Map.entry("forsaken",1));
    private static final Set<String> RECIPES = Set.of("minecraft:crafting_shaped", "minecraft:crafting_shapeless",
            "minecraft:stonecutting", "minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking", "atum:quern", "atum:spinning_wheel", "atum:kiln");
    private static final Set<String> STONE_TAGS = Set.of("forge:stone/alabaster", "forge:stone/porphyry", "forge:stone/limestone");

    static Map<String, byte[]> assets(Map<String, byte[]> original) {
        var result = new HashMap<String, byte[]>();
        CaravanArmor.textures(original, result);
        for (var wood : PalmWork.WOODS.keySet()) {
            result.put("textures/entity/signs/" + wood + ".png", original.get("assets/minecraft/textures/entity/signs/atum_" + wood + ".png"));
        }
        var pending = new java.util.ArrayDeque<String>();
        pending.add("textures/block/portal.png");
        DisplayCase.NAMES.forEach(name -> pending.add("textures/block/" + name + ".png"));
        pending.add("textures/gui/desert_wolf.png");
        pending.add("textures/gui/camel.png");
        original.keySet().stream().filter(path -> path.startsWith("assets/atum/textures/entity/") && path.endsWith(".png"))
                .map(path -> path.substring("assets/atum/".length())).forEach(pending::add);
        for (String creature : java.util.List.of("camel","desert_rabbit","desert_wolf","quail","scarab","serval","villager")) {
            pending.add("models/item/" + creature + "_spawn_egg.json");
        }
        pending.add("textures/hud/sandstormoverlay.png");
        pending.add("textures/hud/sandstormwip.png");
        pending.add("sounds.json");
        pending.add("sounds/pharaohspawn.ogg");
        pending.add("textures/mob_effect/marked_for_death.png");
        pending.add("textures/gui/trap.png");
        pending.add("textures/gui/kiln.png");
        pending.add("textures/entity/tefnuts_call.png");
        for (String shield : Set.of("stoneguard_shield", "brigand_shield", "atems_protection")) pending.add("textures/shield/" + shield + ".png");
        DivineArrow.ARROWS.keySet().forEach(arrow -> pending.add("textures/arrow/arrow_" + arrow + ".png"));
        pending.add("textures/gui/godforge.png");
        DesertLights.FLAMES.keySet().forEach(name -> {
            pending.add("particles/" + name + "_flame.json");
            pending.add("textures/particle/" + name + "_flame.png");
        });
        for (String box : Set.of("limestone_chest", "sarcophagus", "limestone_chest_left", "limestone_chest_right", "palm_crate", "deadwood_crate")) {
            pending.add("textures/entity/chest/" + box + ".png");
        }
        pending.add("models/block/quern_stone.json");
        pending.add("models/item/scarab.json");
        for (String god : Masonry.GODS) {
            pending.add("textures/entity/pharaoh_" + god + ".png");
            pending.add("textures/entity/orb/orb_" + god + ".png");
        }
        pending.add("models/item/pharaoh_spawn_egg.json");
        MOB_SKINS.forEach((name, variants) -> {
            pending.add("models/item/" + name + "_spawn_egg.json");
            for (int i = 0; i < variants; i++) {
                pending.add("textures/entity/" + name + (variants > 1 ? "_" + i : "") + ".png");
            }
        });
        FieldSupplies.ITEMS.keySet().forEach(id -> pending.add("models/item/" + id + ".json"));
        original.keySet().stream().filter(path -> path.startsWith("assets/atum/lang/"))
                .forEach(path -> pending.add(path.substring("assets/atum/".length())));
        for (String id : Masonry.BLOCKS.keySet()) {
            pending.add("blockstates/" + id + ".json");
            if (Masonry.hasItem(Masonry.BLOCKS.get(id))) pending.add("models/item/" + id + ".json");
        }
        // 仅向资源管理器公开已注册内容引用的模型与贴图，跳过旧版其余资源。
        while (!pending.isEmpty()) {
            String path = pending.removeFirst();
            if (result.containsKey(path)) continue;
            byte[] bytes = original.get("assets/atum/" + path);
            if (bytes == null) throw new IllegalStateException("Missing local Atum asset: " + path);
            if (path.equals("models/item/tefnuts_call_gui.json") || path.equals("models/item/dry_grass.json")) {
                var model = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                model.remove("loader");
                model.addProperty("parent", "minecraft:item/generated");
                if (path.endsWith("dry_grass.json")) model.getAsJsonObject("textures").addProperty("layer0", "minecraft:block/grass");
                bytes = model.toString().getBytes(StandardCharsets.UTF_8);
            }
            if (path.equals("models/item/tefnuts_call.json")) {
                var model = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                model.addProperty("loader", "forge:separate_transforms");
                bytes = model.toString().getBytes(StandardCharsets.UTF_8);
            }
            if (path.startsWith("blockstates/") || path.startsWith("models/block/")) {
                var model = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                if (path.endsWith("_door.json") && path.startsWith("blockstates/")) {
                    convertDoor(original, result, pending, model, path.substring(12, path.length() - 5));
                } else if (path.equals("blockstates/dry_grass.json")) {
                    dryGrassModel(result, model, "", "grass");
                } else if (path.equals("blockstates/tall_dry_grass.json")) {
                    dryGrassModel(result, model, "half=lower", "tall_grass_bottom");
                    dryGrassModel(result, model, "half=upper", "tall_grass_top");
                } else if (path.startsWith("models/block/")) {
                    if (path.startsWith("models/block/ophidian_tongue_")) vinePlanes(model);
                    if (path.contains("glass")) model.addProperty("render_type", "minecraft:translucent");
                    else if (path.matches(".*(torch|scaffolding|grass|papyrus|ladder|leaves|sapling|shrub|emmer|flax|date_stage|chain|lantern|trapdoor|ophidian|anputs|weed).*")) {
                        model.addProperty("render_type", "minecraft:cutout");
                    }
                }
                bytes = model.toString().getBytes(StandardCharsets.UTF_8);
            }
            result.put(path, bytes);
            if (path.endsWith(".png")) {
                if (original.containsKey("assets/atum/" + path + ".mcmeta")) pending.add(path + ".mcmeta");
            } else if (path.startsWith("models/") || path.startsWith("blockstates/")) {
                queueReferences(JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)), pending);
            }
        }
        return Map.copyOf(result);
    }

    // 原版草的渲染层按方块注册，借用父模型时需要给阿图姆的方块单独声明透明裁切。
    private static void dryGrassModel(Map<String, byte[]> result, JsonObject state, String variant, String parent) {
        String name = parent.replace("grass", "dry_grass");
        var model = new JsonObject();
        model.addProperty("parent", "minecraft:block/" + parent);
        model.addProperty("render_type", "minecraft:cutout");
        result.put("models/block/" + name + ".json", model.toString().getBytes(StandardCharsets.UTF_8));
        state.getAsJsonObject("variants").getAsJsonObject(variant).addProperty("model", "atum:block/" + name);
        com.mojang.logging.LogUtils.getLogger().debug("Mapped atum:block/{} to minecraft:block/{} with cutout rendering", name, parent);
    }

    // 旧版藤蔓的多面父模型已经移除。保留状态文件的旋转，在本地按贴附方向生成双面片。
    private static void vinePlanes(JsonObject model) {
        String variant = model.remove("parent").getAsString().substring("block/vine_".length());
        String sides = switch (variant.replace("u","")) {
            case "1" -> "s";
            case "2" -> "en";
            case "2_opposite" -> "ew";
            case "3" -> "ens";
            case "4" -> "ensw";
            case "" -> "";
            default -> throw new IllegalArgumentException("Unsupported vine variant " + variant);
        };
        if (variant.contains("u")) sides += "u";
        var elements = new com.google.gson.JsonArray();
        for (char side : sides.toCharArray()) {
            var plane = new JsonObject();
            int axis = side == 'u' ? 1 : side == 'w' || side == 'e' ? 0 : 2;
            float offset = side == 'n' || side == 'w' ? 0.8F : 15.2F;
            var from = new com.google.gson.JsonArray();
            var to = new com.google.gson.JsonArray();
            for (int i=0; i<3; i++) {
                from.add(i == axis ? offset : 0F);
                to.add(i == axis ? offset : 16F);
            }
            plane.add("from",from);
            plane.add("to",to);
            var faces = new JsonObject();
            String[] normals = switch (side) {
                case 'w','e' -> new String[]{"west","east"};
                case 's','n' -> new String[]{"south","north"};
                default -> new String[]{"up","down"};
            };
            for (String normal : normals) {
                var face = new JsonObject();
                face.addProperty("texture","#vine");
                face.add("uv",JsonParser.parseString("[0,0,16,16]"));
                faces.add(normal,face);
            }
            plane.add("faces",faces);
            elements.add(plane);
        }
        model.add("elements",elements);
    }

    private static void convertDoor(Map<String, byte[]> source, Map<String, byte[]> result, java.util.Queue<String> pending,
                                    JsonObject state, String id) {
        for (var variant : state.getAsJsonObject("variants").entrySet()) {
            String properties = variant.getKey();
            String half = properties.contains("half=lower") ? "bottom" : "top";
            String side = properties.contains("hinge=left") ? "left" : "right";
            String suffix = half + "_" + side + (properties.contains("open=true") ? "_open" : "");
            String name = "block/" + id + "_" + suffix;
            var target = variant.getValue().getAsJsonObject();
            String old = target.get("model").getAsString().substring(5);
            byte[] bytes = source.get("assets/atum/models/" + old + ".json");
            var model = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            model.addProperty("parent", "minecraft:block/door_" + suffix);
            model.addProperty("render_type", "minecraft:cutout");
            queueReferences(model, pending);
            result.put("models/" + name + ".json", model.toString().getBytes(StandardCharsets.UTF_8));
            target.addProperty("model", "atum:" + name);
        }
    }

    private static void queueReferences(JsonElement node, java.util.Queue<String> pending) {
        if (node.isJsonArray()) {
            node.getAsJsonArray().forEach(child -> queueReferences(child, pending));
        } else if (node.isJsonObject()) {
            for (var entry : node.getAsJsonObject().entrySet()) {
                String key = entry.getKey();
                var value = entry.getValue();
                if (key.equals("textures")) {
                    for (var texture : value.getAsJsonObject().entrySet()) {
                        String id = texture.getValue().getAsString();
                        if (id.startsWith("atum:")) pending.add("textures/" + id.substring(5) + ".png");
                    }
                } else if ((key.equals("model") || key.equals("parent")) && value.isJsonPrimitive()) {
                    String id = value.getAsString();
                    if (id.startsWith("atum:")) pending.add("models/" + id.substring(5) + ".json");
                } else {
                    queueReferences(value, pending);
                }
            }
        }
    }

    static Map<String, byte[]> serverData(Map<String, byte[]> original) {
        var files = new HashMap<>(recipes(original));
        String prefix = "data/atum/loot_tables/";
        original.forEach((key, bytes) -> {
            AtumTemplates.include(key, bytes, files);
            DesertAdvancements.include(key, bytes, files);
            if (!key.startsWith(prefix)) return;
            String path = key.substring(prefix.length());
            if (path.equals("blocks/deadwood_leaves.json")) path = "blocks/dry_leaves.json";
            var table = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            if (path.startsWith("entities/")) table.addProperty("type", "minecraft:entity");
            if (path.equals("blocks/sarcophagus.json")) {
                var condition = table.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries")
                        .get(0).getAsJsonObject().getAsJsonArray("conditions").get(0).getAsJsonObject();
                var properties = new JsonObject();
                properties.add("type", condition.remove("type"));
                condition.add("properties", properties);
            }
            updateToolChecks(table);
            files.put("loot_tables/" + path, table.toString().getBytes(StandardCharsets.UTF_8));
        });
        return Map.copyOf(files);
    }

    private static void asList(JsonObject object, String key, String target) {
        var list = new com.google.gson.JsonArray();
        list.add(object.remove(key));
        object.add(target, list);
    }

    private static void updateToolChecks(JsonElement node) {
        if (node.isJsonArray()) {
            node.getAsJsonArray().forEach(LocalContent::updateToolChecks);
        } else if (node.isJsonObject()) {
            JsonObject obj = node.getAsJsonObject();
            if (obj.has("min") && obj.has("max") && !obj.has("type")
                    && obj.get("min").isJsonPrimitive() && obj.get("max").isJsonPrimitive()) {
                obj.addProperty("type", "minecraft:uniform");
            }
            if (obj.has("properties") && obj.get("properties").isJsonObject()) {
                for (var property : obj.getAsJsonObject("properties").entrySet()) {
                    if (property.getValue().isJsonPrimitive()) {
                        property.setValue(new com.google.gson.JsonPrimitive(property.getValue().getAsString()));
                    }
                }
            }
            if (obj.has("condition") && obj.get("condition").getAsString().equals("minecraft:location_check")) {
                var predicate = obj.getAsJsonObject("predicate");
                if (predicate.has("block")) {
                    var block = predicate.getAsJsonObject("block");
                    if (block.has("block")) asList(block, "block", "blocks");
                }
            }
            if (obj.has("condition") && obj.get("condition").getAsString().equals("minecraft:alternative")) {
                obj.addProperty("condition", "minecraft:any_of");
            }
            if (obj.has("condition") && obj.get("condition").getAsString().equals("minecraft:match_tool")) {
                JsonObject tool = obj.getAsJsonObject("predicate");
                if (tool.has("item")) asList(tool, "item", "items");

            } else {
                obj.entrySet().forEach(entry -> updateToolChecks(entry.getValue()));
            }
        }
    }

    static Map<String, byte[]> recipes(Map<String, byte[]> original) {
        var result = new HashMap<String, byte[]>();
        original.forEach((key, bytes) -> {
            if (!key.startsWith("data/atum/recipes/") && !key.startsWith("data/minecraft/recipes/")) return;
            JsonObject json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            if (json.get("type").getAsString().equals("atum:map_extending_scroll")) {
                result.put("recipes/map_extending_scroll.json", bytes);
                return;
            }
            if (!RECIPES.contains(json.get("type").getAsString()) || !json.has("result") || json.has("conditions")) return;
            if (json.has("ingredient") && json.get("ingredient").isJsonObject()) {
                JsonObject input = json.getAsJsonObject("ingredient");
                if (input.has("count")) json.add("units", input.remove("count"));
            }
            JsonElement output = json.remove("result");
            String id = output.isJsonPrimitive() ? output.getAsString() : output.getAsJsonObject().get("item").getAsString();
            if ((!registered(id) && !id.startsWith("minecraft:")) || !adaptInputs(json)) return;
            if (json.get("type").getAsString().equals("minecraft:stonecutting")) {
                json.addProperty("result", id);
            } else {
                JsonObject stack = output.isJsonObject() ? output.getAsJsonObject() : new JsonObject();
                stack.addProperty("item", id);
                if (json.has("count")) stack.add("count", json.remove("count"));
                json.add("result", stack);
            }
            String path = "recipes/" + key.substring(key.indexOf("/recipes/") + 9);
            if (path.startsWith("recipes/flowers_") && path.endsWith("_to_dye.json")) {
                String color = path.substring("recipes/flowers_".length(), path.length() - "_to_dye.json".length());
                JsonObject empty = new JsonObject();
                empty.addProperty("type", "forge:tag_empty");
                empty.addProperty("tag", "atum:flowers/" + color);
                JsonObject present = new JsonObject();
                present.addProperty("type", "forge:not");
                present.add("value", empty);
                com.google.gson.JsonArray conditions = new com.google.gson.JsonArray();
                conditions.add(present);
                json.add("conditions", conditions);
            }
            result.put(path, json.toString().getBytes(StandardCharsets.UTF_8));
        });
        return Map.copyOf(result);
    }

    private static String convertTag(String tag) {
        if (tag.startsWith("forge:flowers/")) return "#atum:flowers/" + tag.substring(14);
        return switch (tag) {
            case "atum:godshards", "atum:shrub", "atum:threaded_blocks" -> "#" + tag;
            case "forge:palm_logs", "forge:deadwood_logs" -> "#atum:" + tag.substring(6);
            case "forge:planks/palm" -> "atum:palm_planks";
            case "forge:planks/deadwood" -> "atum:deadwood_planks";
            case "forge:crops/emmer" -> "atum:emmer";
            case "forge:crops/flax" -> "atum:flax";
            case "forge:crops/wheat" -> "minecraft:wheat";
            case "forge:ingots/nebu" -> "atum:nebu_ingot";
            case "forge:nuggets/nebu" -> "atum:nebu_drop";
            case "forge:ingots/khnumite" -> "atum:khnumite";
            case "forge:cobblestone", "forge:slimeballs", "forge:leather", "forge:sand", "forge:string",
                    "forge:gunpowder", "forge:stone", "forge:gravel", "forge:paper", "forge:furnace" -> "#" + tag;
            case "forge:sugar_cane" -> "minecraft:sugar_cane";
            case "forge:dusts/blaze" -> "minecraft:blaze_powder";
            case "forge:gems/diamond", "forge:ingots/gold", "forge:ingots/iron", "forge:nuggets/gold",
                    "forge:rods/blaze", "forge:rods/wooden", "forge:gems/quartz", "forge:eggs", "forge:ender_pearls",
                    "forge:storage_blocks/gold", "forge:dusts/redstone" -> "#forge:" + tag.substring(6);
            default -> null;
        };
    }

    private static boolean registered(String id) {
        if (!id.startsWith("atum:")) return false;
        String key = id.substring(5);
        return key.equals("scarab") || FieldSupplies.ITEMS.containsKey(key)
                || Masonry.BLOCKS.containsKey(key) && Masonry.hasItem(Masonry.BLOCKS.get(key));
    }

    // 只转换能完整解析的配方，不能为了让配方生效而删减材料。
    private static boolean adaptInputs(JsonElement node) {
        if (node.isJsonArray()) {
            for (JsonElement ingredient : node.getAsJsonArray()) if (!adaptInputs(ingredient)) return false;
        } else if (node.isJsonObject()) {
            JsonObject obj = node.getAsJsonObject();
            if (obj.has("item") && obj.get("item").isJsonPrimitive()) {
                String id = obj.get("item").getAsString();
                if (!id.startsWith("minecraft:") && !registered(id)) return false;
            }
            if (obj.has("tag") && obj.get("tag").isJsonPrimitive()) {
                String tag = obj.get("tag").getAsString();
                if (STONE_TAGS.contains(tag)) {
                    obj.remove("tag");
                    obj.addProperty("item", "atum:" + tag.substring("forge:stone/".length()));
                } else if (!tag.startsWith("minecraft:")) {
                    String converted = convertTag(tag);
                    if (converted == null) return false;
                    if (converted.startsWith("#")) obj.addProperty("tag", converted.substring(1));
                    else {
                        obj.remove("tag");
                        obj.addProperty("item", converted);
                    }
                }
            }
            for (var entry : obj.entrySet()) if (!adaptInputs(entry.getValue())) return false;
        }
        return true;
    }
}


