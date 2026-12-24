package com.hp.sandbound;

import java.io.*;
import java.util.*;
import net.minecraft.nbt.*;

final class AtumTemplates {
    private static final String ROOT = "data/atum/structures/";

    static void include(String path, byte[] data, Map<String, byte[]> output) {
        if (!path.startsWith(ROOT) || !path.endsWith(".nbt")) return;
        String name = path.substring(ROOT.length());
        try {
            CompoundTag template = NbtIo.readCompressed(new ByteArrayInputStream(data));
            ListTag palette = template.getList("palette", Tag.TAG_COMPOUND);
            for (Tag entry : palette) {
                var state = (CompoundTag)entry;
                switch (state.getString("Name")) {
                    // 先保留旧模板的功能标记，交给结构处理器按本次生成位置解析。
                    case "minecraft:structure_block" -> {
                        state.putString("Name", "minecraft:barrier");
                        state.remove("Properties");
                    }
                    case "atum:wall_pharaoh_torch_unlit" -> state.putString("Name", "atum:wall_nebu_torch_unlit");
                    case "atum:sarcophagus" -> state.getCompound("Properties").putString("locked", Boolean.toString(name.equals("pyramid.nbt")));
                }
            }
            for (Tag entry : template.getList("blocks", Tag.TAG_COMPOUND)) {
                var block = (CompoundTag)entry;
                if (!block.contains("nbt")) continue;
                var tile = block.getCompound("nbt");
                switch (tile.getString("id")) {
                    case "minecraft:structure_block" -> {
                        var marker = new CompoundTag();
                        marker.putString("AtumMarker", tile.getString("metadata"));
                        if (tile.getString("metadata").equals("Crate"))
                            marker.putDouble("Chance", name.startsWith("ruins/")?0.15:name.equals("girafi_tomb.nbt")?1.0:0.20);
                        block.put("nbt", marker);
                    }
                    case "atum:sign" -> tile.putString("id","minecraft:sign");
                    case "atum:limestone_curio_display" -> tile.putString("id", "atum:curio_display");
                    case "atum:limestone_chest" -> {
                        if (name.equals("pyramid.nbt") || name.equals("tomb.nbt")) {
                            tile.remove("Items");
                            tile.putString("LootTable", "atum:chests/" + (name.equals("pyramid.nbt") ? "pyramid_chest" : "tomb"));
                        }
                    }
                    case "atum:sarcophagus" -> {
                        tile.remove("Items");
                        if (name.equals("girafi_tomb.nbt")) {
                            var state=palette.getCompound(block.getInt("state"));
                            boolean special=state.getCompound("Properties").getString("type").equals("right");
                            tile.putString("LootTable",special?"atum:chests/girafi_tomb":"atum:chests/pharaoh");
                        }
                    }
                    case "atum:crate" -> {
                        if (!tile.contains("LootTable") && tile.getList("Items", Tag.TAG_COMPOUND).isEmpty()) {
                            tile.remove("Items");
                            tile.putString("LootTable", name.startsWith("village/") ? "atum:chests/village_crate" : "atum:chests/crate");
                        }
                    }
                }
            }
            for (var entity:template.getList("entities",Tag.TAG_COMPOUND)) {
                var mob=((CompoundTag)entity).getCompound("nbt");
                if (mob.getString("id").equals("atum:camel")) mob.putInt("AtumCoat",mob.getInt("Variant"));
                upgradeMob((CompoundTag)entity, mob, NbtUtils.getDataVersion(template,500));
            }
            var bytes = new ByteArrayOutputStream();
            NbtIo.writeCompressed(template, bytes);
            output.put("structures/" + name, bytes.toByteArray());
        } catch (IOException ex) {
            throw new IllegalArgumentException("Invalid Atum template " + name, ex);
        }
    }

    private static void upgradeMob(CompoundTag entry, CompoundTag mob, int version) {
        // 原版结构数据修复器不认识模组实体。按对应的原版类型升级通用字段，再恢复独立实体名称。
        String id = mob.getString("id");
        String schema = switch (id) {
            case "atum:villager_male", "atum:villager_female" -> "minecraft:villager";
            case "atum:camel" -> "minecraft:donkey";
            case "atum:desert_wolf" -> "minecraft:wolf";
            case "atum:quail" -> "minecraft:chicken";
            default -> null;
        };
        if (schema == null) return;
        var record = mob.copy();
        record.putString("id", schema);
        var entries = new ListTag();
        entries.add(record);
        var chunk = new CompoundTag();
        chunk.put("Entities", entries);
        chunk.putIntArray("Position", new int[]{0, 0});
        var upgraded = net.minecraft.util.datafix.DataFixTypes.ENTITY_CHUNK.updateToCurrentVersion(
                net.minecraft.util.datafix.DataFixers.getDataFixer(), chunk, version).getList("Entities",Tag.TAG_COMPOUND);
        if (upgraded.size()!=1) throw new IllegalStateException("Failed to upgrade structure entity " + id);
        var result = upgraded.getCompound(0);
        result.putString("id", id);
        entry.put("nbt", result);
    }
}
