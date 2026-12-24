package com.hp.atumloader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class OriginalArchive {
    public static final String NAME = "Atum-1.16.5-2.2.12.jar";
    private static final int SIZE = 4_590_649;
    private static final String SHA256 = "b06ef313f1759c04a28587ceecf8c6d838ac079be55b1a89ad9aa8a58907079f";
    private static final String ASSETS = "assets/atum/";
    private static final String DATA = "data/atum/";

    // 校验和读取使用同一份快照，不在游戏运行期间持有原包文件句柄。
    static byte[] verify(Path mods) throws IOException {
        Path source = mods.resolve(NAME);
        if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS) || Files.size(source) != SIZE) {
            throw new IOException("Missing or incorrect original file in mods/" + NAME);
        }
        byte[] snapshot;
        try (var stream = Files.newInputStream(source, LinkOption.NOFOLLOW_LINKS)) {
            snapshot = stream.readNBytes(SIZE + 1);
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(snapshot);
            if (!SHA256.equals(HexFormat.of().formatHex(digest))) {
                throw new IOException("Original file checksum mismatch: " + NAME);
            }
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }

        return snapshot;
    }

    public static Map<String, byte[]> open(Path mods, boolean client) throws IOException {
        byte[] snapshot = verify(mods);
        var contents = new HashMap<String, byte[]>();
        try (var zip = new ZipInputStream(new ByteArrayInputStream(snapshot))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
                String path = entry.getName();
                if (entry.isDirectory()) continue;
                if (path.equals("assets/atum/lang/en_us.json") || client && (path.equals("assets/minecraft/textures/entity/signs/atum_palm.png")
                        || path.equals("assets/minecraft/textures/entity/signs/atum_deadwood.png"))) {
                    contents.put(path, zip.readAllBytes());
                    continue;
                }
                if (path.matches("data/(?:atum|minecraft|forge|curios)/tags/(?:items|blocks)/[a-z0-9_/]+\\.json")
                        || path.startsWith(DATA + "structures/") && path.endsWith(".nbt")
                        || (path.startsWith("data/minecraft/recipes/") || path.startsWith(DATA + "recipes/") || path.startsWith(DATA + "loot_tables/") || path.startsWith(DATA + "advancements/")) && path.endsWith(".json")
                        || client && path.startsWith(ASSETS) && isAsset(path.substring(ASSETS.length()))) {
                    contents.put(path, zip.readAllBytes());
                }
            }
        }
        return Map.copyOf(contents);
    }

    private static boolean isAsset(String path) {
        return path.equals("sounds.json") || path.equals("sounds/pharaohspawn.ogg")
                || path.startsWith("textures/") && (path.endsWith(".png") || path.endsWith(".png.mcmeta"))
                || (path.startsWith("models/") || path.startsWith("blockstates/") || path.startsWith("lang/") || path.startsWith("particles/"))
                    && path.endsWith(".json");
    }
}

