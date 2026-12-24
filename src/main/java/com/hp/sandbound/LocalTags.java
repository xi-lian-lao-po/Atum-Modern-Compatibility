package com.hp.sandbound;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class LocalTags {
    private static String translate(String namespace,String key) {
        if (namespace.equals("minecraft") && key.equals("carpets")) return "minecraft:wool_carpets";
        if (!namespace.equals("forge")) return namespace+":"+key;
        if (key.equals("palm_logs") || key.equals("deadwood_logs") || key.startsWith("flowers/")) return "atum:"+key;
        return "forge:"+key;
    }

    static Map<String,Map<String,byte[]>> load(Map<String,byte[]> archive,Map<String,byte[]> data) {
        var tags=new TreeMap<String,Set<String>>();
        archive.forEach((path,bytes)->{
            if (!path.contains("/tags/") || !path.startsWith("data/")) return;
            String[] parts=path.substring(0,path.length()-5).split("/",5);
            String kind=parts[3].equals("blocks")?"blocks":"items";
            String[] id=translate(parts[1],parts[4]).split(":",2);
            String file=id[0]+"/tags/"+kind+"/"+id[1]+".json";
            var members=tags.computeIfAbsent(file,k->new TreeSet<>());
            var json=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
            for (var element:json.getAsJsonArray("values")) {
                String name=element.getAsString();
                if (name.startsWith("#forge:")) name="#"+translate("forge",name.substring(7));
                members.add(name);
            }
            if (file.equals("forge/tags/items/paper.json")) members.add("minecraft:paper");
        });
        var packs=new HashMap<String,Map<String,byte[]>>();
        packs.put("atum",new HashMap<>(data));
        tags.forEach((file,members)->{
            var tag=new JsonObject();
            tag.addProperty("replace",false);
            var values=new JsonArray();
            members.forEach(values::add);
            tag.add("values",values);
            var id=file.split("/",2);
            packs.computeIfAbsent(id[0],k->new HashMap<>()).put(id[1],tag.toString().getBytes(StandardCharsets.UTF_8));
        });
        return packs;
    }
}
