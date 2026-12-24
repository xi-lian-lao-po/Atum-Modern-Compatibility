# Atum 高版本兼容附属 · 1.20.1 Forge

Unofficial Atum Modern Compatibility for Minecraft 1.20.1 Forge. Install the [add-on](https://www.curseforge.com/minecraft/mc-mods/atum-modern-compatibility-unofficial) and the unchanged [Atum 2.2.12](https://www.curseforge.com/minecraft/mc-mods/atum/files/3990329) by Shadowclaimer, Girafi and the Atum team in the `mods/` folder on both client and server. The add-on reads resources from the local original JAR and keeps Forge from running its legacy code.

当前为 0.1.0-dev 非官方开发版，以 [Atum 2.2.12 正式版](https://www.curseforge.com/minecraft/mc-mods/atum/files/3990329) 为对照。兼容附属加载自己的玩法代码，读取玩家本地的原版资源。独立 Mod ID 为 `atum_modern_compat`，方块、物品、实体和维度等内容沿用 `atum` 命名空间。

## 安装

使用 Minecraft 1.20.1、Java 17 和 Forge 47.4.23，在新存档中试用。客户端和独立服务端都要在各自的 `mods/` 根目录放入以下文件。

- `atum_modern_compat-1.20.1-forge-0.1.0-dev-fix.jar` 为本附属的修复发布包，包含定位服务和游戏模块。不要同时安装旧的 `probe` 测试包或内部的 `atum-game.jar`。
- `Atum-1.16.5-2.2.12.jar` 需要从上述原作页面单独下载，保留原文件和名称。文件大小为 4,590,649 字节。其他版本、改名、修改和符号链接都无法通过校验。
- 要佩戴饰品，请安装 Forge 1.20.1 版 Curios，验证版本为 5.14.1。包含手镯、护符、项链与戒指四类槽位。未安装时没有饰品栏，六件特殊饰品仍可通过主手或副手触发效果。

不要混装旧 Atum Reborn、重复原包、其他注册同名内容的实现，或强制加载旧 Forge 模组的兼容工具。旧存档的映射与数据升级未验证。

## 进入阿图姆

1. 在主世界用砂岩铺满 5 × 5 的地基，在上面围一圈砂岩，留下 3 × 3 的内池。
2. 在围边的四角各向上再放两块砂岩，把池内一层填满水。
3. 将圣甲虫物品 `atum:scarab` 扔进水中。激活后进入池内即可传送，目标维度为 `atum:atum`。回程使用配对池。刚到达时先离开传送池，等传送冷却结束再进入。

服务端配置在存档的 `serverconfig/atum_modern_compat-server.toml`，包括精英怪和首领的属性、沙暴、开局地点及神器对环境的影响。爆炸箭破坏方块、火箭点火和真实雷击默认开启。客户端雾效在 `config/atum_modern_compat-client.toml`。

## 构建与排查

在工程目录运行 `.\gradlew.bat compileJava processResources` 检查源码与资源。完整构建用 `.\gradlew.bat compatJar`。框架为 ForgeGradle 6 和 Gradle 8.8。Curios API 只参与编译。离线构建需要先具备依赖缓存。

定位器通过 Forge 的 IModLocator 服务，在目录扫描前按固定路径和 SHA-256 验证原作，只向 `ModDirTransformerDiscoverer.found` 追加该路径。该字段属于 Forge 内部实现，更换加载器版本或混用其他定位插件后需要重新验证。附属不执行原作类，不移动或重写原包，也不关闭其他模组的前置检查。

启动时查看日志中的 `ATUM_LOCATOR` 和 `Atum Modern Compatibility verified`。游戏模块会再次检查原包内存快照并生成本地资源包和数据包。双端都需要原文件。

原作由 Shadowclaimer、Girafi 和 Atum 团队创作。本仓库仅提供非官方兼容附属，原包请从原作者页面获取。
