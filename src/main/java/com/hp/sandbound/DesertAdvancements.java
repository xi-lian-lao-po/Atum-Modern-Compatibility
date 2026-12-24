package com.hp.sandbound;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class DesertAdvancements {
    static void include(String path,byte[] source,Map<String,byte[]> result) {
        String prefix="data/atum/advancements/";
        if (!path.startsWith(prefix) || !path.endsWith(".json")) return;
        var data=JsonParser.parseString(new String(source,StandardCharsets.UTF_8)).getAsJsonObject();
        for (var entry:data.getAsJsonObject("criteria").entrySet()) {
            var criterion=entry.getValue().getAsJsonObject();
            var conditions=criterion.getAsJsonObject("conditions");
            switch (criterion.get("trigger").getAsString()) {
                case "minecraft:inventory_changed" -> {
                    for (var predicate:conditions.getAsJsonArray("items")) updateItem(predicate.getAsJsonObject());
                }
                case "consume_item","minecraft:consume_item" -> updateItem(conditions.getAsJsonObject("item"));
                case "minecraft:location" -> {
                    var location=new JsonObject();
                    if (conditions.has("biome")) location.add("biome",conditions.remove("biome"));
                    if (conditions.has("feature")) location.add("structure",conditions.remove("feature"));
                    if (location.size()==0) throw new IllegalStateException("Missing Atum advancement location "+path);
                    var player=new JsonObject();
                    player.add("location",location);
                    conditions.add("player",player);
                }
                case "minecraft:placed_block" -> {
                    var block=new JsonObject();
                    var blocks=new JsonArray();
                    blocks.add(conditions.remove("block"));
                    block.add("blocks",blocks);
                    var location=new JsonObject();
                    location.add("block",block);
                    var check=new JsonObject();
                    check.addProperty("condition","minecraft:location_check");
                    check.add("predicate",location);
                    var checks=new JsonArray();
                    checks.add(check);
                    conditions.add("location",checks);
                }
            }
        }
        result.put("advancements/"+path.substring(prefix.length()),data.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void updateItem(JsonObject predicate) {
        if (predicate.has("item")) {
            var items = new JsonArray();
            items.add(predicate.remove("item"));
            predicate.add("items",items);
        }
    }
}
