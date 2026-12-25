package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IWailaConfig;

// Jade 可选联动插件：仅由 Jade 通过注解扫描发现，主模组代码不静态引用本类，未安装 Jade 时双端均不会触发加载。
// 椰枣方块（atum:date_block）继承自原版 CropBlock（AGE 0..7），已由 Jade 内置 CropProgressProvider 统一显示生长百分比与成熟状态，此处不再重复注册。
@WailaPlugin("atum_modern_compat")
public class JadeLink implements IWailaPlugin {
    public JadeLink() {
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // 默认优先级 0：在 Jade 内置伪装回调（-10）之后、数据包隐形展示框伪装回调（5000）之前执行。
        registration.addRayTraceCallback((hitResult, accessor, originalAccessor) ->
                hideLimestoneDoor(registration, accessor));
    }

    private static Accessor<?> hideLimestoneDoor(IWailaClientRegistration registration, Accessor<?> accessor) {
        // 遵循 Jade 11.13.3 的内置伪装开关、低视力辅助及创造/旁观模式豁免规则。
        if (registration.maybeLowVisionUser() || !IWailaConfig.get().getGeneral().getBuiltinCamouflage()) {
            return accessor;
        }
        if (!(accessor instanceof BlockAccessor blockAccessor) || blockAccessor.isFakeBlock()) {
            return accessor;
        }
        Player player = blockAccessor.getPlayer();
        if (player != null && (player.isCreative() || player.isSpectator())) {
            return accessor;
        }
        Block disguise = resolveDisguise(blockAccessor.getBlock());
        if (disguise == null) {
            return accessor;
        }
        // 替换方块状态并清空方块实体引用，使图标、名称、模组名、注册名、挖掘工具与方块状态均伪装为对应石灰岩方块。
        return registration.blockAccessor()
                .from(blockAccessor)
                .blockEntity(() -> null)
                .blockState(disguise.defaultBlockState())
                .build();
    }

    private static Block resolveDisguise(Block block) {
        if (!(block instanceof DoorBlock)) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (!"atum".equals(id.getNamespace())) {
            return null;
        }
        String path = id.getPath();
        if (!path.contains("limestone") || !path.contains("_door")) {
            return null;
        }
        ResourceLocation targetId = new ResourceLocation(id.getNamespace(), path.replace("_door", ""));
        return BuiltInRegistries.BLOCK.getOptional(targetId)
                .filter(target -> target != block)
                .orElse(null);
    }
}
