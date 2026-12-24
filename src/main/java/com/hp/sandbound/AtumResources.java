package com.hp.sandbound;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;
import org.hp.hpslib.archive.addon_atum_modern_compat.OriginalArchive;

final class AtumResources {
    private static final String ASSETS = "assets/atum/";
    private static final String DATA = "data/atum/";
    private static final Pattern TAGS = Pattern.compile("data/(?:atum|minecraft|forge|curios)/tags/(?:items|blocks)/[a-z0-9_/]+\\.json");
    // 以官方文件 3990329 和原有两端白名单为基线，防止发现后被替换或漏读资源。
    private static final String CLIENT = "4365d11b0e980fde29e3a16e52fa0484fd0fc0366ed42e0e99f9264763c6d67b";
    private static final String SERVER = "07291c46775b553df0870b02be2002711aee0242dd9551701c9132ec77ac4cce";

    private AtumResources() {}

    static Map<String, byte[]> load(boolean client) throws IOException {
        var contents = new HashMap<String, byte[]>();
        try (var original = OriginalArchive.open("atum")) {
            for (String path : original.list("")) {
                if (included(path, client)) contents.put(path, original.read(path));
            }
        }
        if (!(client ? CLIENT : SERVER).equals(digest(contents))) {
            throw new IOException("Atum 2.2.12 resource snapshot mismatch");
        }
        return Map.copyOf(contents);
    }

    private static boolean included(String path, boolean client) {
        if (path.equals("assets/atum/lang/en_us.json") || TAGS.matcher(path).matches()) return true;
        if (path.startsWith(DATA + "structures/") && path.endsWith(".nbt")) return true;
        if (path.endsWith(".json") && (path.startsWith("data/minecraft/recipes/")
                || path.startsWith(DATA + "recipes/") || path.startsWith(DATA + "loot_tables/")
                || path.startsWith(DATA + "advancements/"))) return true;
        return client && (path.equals("assets/minecraft/textures/entity/signs/atum_palm.png")
                || path.equals("assets/minecraft/textures/entity/signs/atum_deadwood.png")
                || path.startsWith(ASSETS) && isAsset(path.substring(ASSETS.length())));
    }

    // 对排序后的白名单快照逐项校验，长度和路径也参与摘要。
    private static String digest(Map<String, byte[]> contents) {
        try {
            var sha = MessageDigest.getInstance("SHA-256");
            for (String path : new java.util.TreeSet<>(contents.keySet())) {
                byte[] bytes = contents.get(path);
                sha.update(path.getBytes(StandardCharsets.UTF_8));
                sha.update((byte) 0);
                sha.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
                sha.update(bytes);
            }
            return HexFormat.of().formatHex(sha.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }


    private static boolean isAsset(String path) {
        return path.equals("sounds.json") || path.equals("sounds/pharaohspawn.ogg")
                || path.startsWith("textures/") && (path.endsWith(".png") || path.endsWith(".png.mcmeta"))
                || (path.startsWith("models/") || path.startsWith("blockstates/") || path.startsWith("lang/") || path.startsWith("particles/"))
                    && path.endsWith(".json");
    }
}
