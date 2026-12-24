package com.hp.sandbound;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.*;

final class StorageRenderer extends ChestRenderer<DesertStorage.Container> {
    private final java.util.Map<String, Material> materials = new java.util.HashMap<>();

    StorageRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Material getMaterial(DesertStorage.Container box, ChestType type) {
        String name = BuiltInRegistries.BLOCK.getKey(box.getBlockState().getBlock()).getPath();
        if (type != ChestType.SINGLE && name.equals("limestone_chest")) name += "_" + type.getSerializedName();
        return materials.computeIfAbsent(name, id -> new Material(Sheets.CHEST_SHEET, OasisBlocks.key("entity/chest/" + id)));
    }

    static IClientItemExtensions itemRenderer() {
        return new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    var game = Minecraft.getInstance();
                    var dispatcher = game.getBlockEntityRenderDispatcher();
                    renderer = new BlockEntityWithoutLevelRenderer(dispatcher, game.getEntityModels()) {
                        private final DesertStorage.Container box = new DesertStorage.Container(BlockPos.ZERO,
                                OasisBlocks.get("limestone_chest").defaultBlockState());

                        @Override
                        public void renderByItem(ItemStack stack, ItemDisplayContext view, PoseStack pose,
                                                 MultiBufferSource buffers, int light, int overlay) {
                            dispatcher.renderItem(box, pose, buffers, light, overlay);
                        }
                    };
                }
                return renderer;
            }
        };
    }

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(DesertStorage.CHEST.get(), StorageRenderer::new);
            event.registerBlockEntityRenderer(DesertStorage.CRATE.get(), StorageRenderer::new);
        });
    }
}
