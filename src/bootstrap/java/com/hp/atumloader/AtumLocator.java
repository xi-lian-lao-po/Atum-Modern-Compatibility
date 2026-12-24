package com.hp.atumloader;

import com.mojang.logging.LogUtils;
import cpw.mods.modlauncher.api.NamedPath;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.ModDirTransformerDiscoverer;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;

public final class AtumLocator extends AbstractJarFileModLocator {
    private Path moduleRoot;

    @Override
    public String name() {
        return "Atum verified archive locator";
    }

    @Override
    public void initArguments(Map<String, ?> arguments) {
        if (moduleRoot != null) return;
        Path mods = FMLPaths.MODSDIR.get();
        try {
            OriginalArchive.verify(mods);
            Path root = openGameModule();
            excludeVerifiedFile(mods.resolve(OriginalArchive.NAME));
            moduleRoot = root;
            LogUtils.getLogger().info("ATUM_LOCATOR verified and excluded {} from Forge mod discovery", OriginalArchive.NAME);
        } catch (ReflectiveOperationException | IOException | URISyntaxException | RuntimeException failure) {
            throw new IllegalStateException("Atum compatibility startup failed. Check mods/" + OriginalArchive.NAME
                    + " (CurseForge 3990329) and the Forge loader version.", failure);
        }
    }

    // 使用 Forge 自带的嵌套文件系统。生命周期与游戏模块及其资源相同。
    private static Path openGameModule() throws IOException, URISyntaxException {
        var url = AtumLocator.class.getResource("/META-INF/atum/atum-game.jar");
        if (url == null) throw new IOException("Missing embedded Atum compatibility module");
        var file = Path.of(url.toURI());
        URI id = new URI("jij:" + file.toAbsolutePath().toUri().getRawSchemeSpecificPart()).normalize();
        return FileSystems.newFileSystem(id, Map.of("packagePath", file)).getPath("/");
    }

    // Forge 47 没有公开排除单个候选文件的接口。仅追加已校验原包，不替换列表或删除其他服务。
    @SuppressWarnings("unchecked")
    private static void excludeVerifiedFile(Path file) throws ReflectiveOperationException {
        if (ModDirTransformerDiscoverer.allExcluded().contains(file)) return;
        var field = ModDirTransformerDiscoverer.class.getDeclaredField("found");
        if (!field.trySetAccessible()) throw new IllegalStateException("Forge discovery list is inaccessible");
        var paths = (List<NamedPath>) field.get(null);
        paths.add(new NamedPath("atum_modern_compat.resources", file));
        if (!ModDirTransformerDiscoverer.allExcluded().contains(file)) {
            throw new IllegalStateException("Forge did not accept the Atum archive exclusion");
        }
    }

    @Override
    public Stream<Path> scanCandidates() {
        if (moduleRoot == null) throw new IllegalStateException("Atum locator not initialized");
        return Stream.of(moduleRoot);
    }
}
