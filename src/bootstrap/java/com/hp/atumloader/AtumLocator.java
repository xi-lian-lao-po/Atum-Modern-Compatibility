package com.hp.atumloader;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.ModDirTransformerDiscoverer;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;
import org.hp.hpslib.bootstrap.addon_atum_modern_compat.ArchiveLocator;

/** 原包是必需输入。HPSlib 负责实际匹配与排除，这里只把未选中转为明确的安装错误。 */
public final class AtumLocator extends AbstractJarFileModLocator {
    private static final String NAME = "Atum-1.16.5-2.2.12.jar";
    private final ArchiveLocator archives = new ArchiveLocator();

    @Override
    public String name() {
        return "Atum required archive";
    }

    @Override
    public void initArguments(Map<String, ?> arguments) {
        Path file = FMLPaths.MODSDIR.get().resolve(NAME);
        try {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) != 4_590_649L) {
                throw new IOException("Missing, linked or incorrectly sized original archive");
            }
            if (ModDirTransformerDiscoverer.allExcluded().contains(file)) {
                throw new IOException("Original archive already claimed by another locator");
            }
            archives.initArguments(arguments);
            if (!ModDirTransformerDiscoverer.allExcluded().contains(file)) {
                throw new IOException("Original archive failed identity checks or has conflicting copies");
            }
            LogUtils.getLogger().info("ATUM_LOCATOR HPSlib verified and excluded {}", NAME);
        } catch (IOException | RuntimeException error) {
            throw new IllegalStateException("Atum compatibility requires exactly one unmodified mods/" + NAME
                    + " (CurseForge file 3990329). Remove duplicate copies and restore the original filename.", error);
        }
    }

    @Override
    public Stream<Path> scanCandidates() {
        return archives.scanCandidates();
    }
}
