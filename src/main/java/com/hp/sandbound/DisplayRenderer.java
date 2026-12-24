package com.hp.sandbound;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.*;

final class DisplayRenderer extends BlockEntityWithoutLevelRenderer {
    private final ModelPart stand;

    private DisplayRenderer(Minecraft game) {
        super(game.getBlockEntityRenderDispatcher(), game.getEntityModels());
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("display", CubeListBuilder.create().texOffs(48, 0).addBox(-2, -7, -2, 4, 6, 4)
                .texOffs(24, 21).addBox(-5, -8, -5, 10, 1, 10).addBox(-5, -1, -5, 10, 1, 10)
                .texOffs(0, 0).addBox(-4, -16, -4, 8, 8, 8), PartPose.ZERO);
        stand = LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    static IClientItemExtensions itemRenderer() {
        return new IClientItemExtensions() {
            private DisplayRenderer renderer;
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new DisplayRenderer(Minecraft.getInstance());
                return renderer;
            }
        };
    }

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(DisplayCase.TYPE.get(), ctx -> {
            var renderer = new DisplayRenderer(Minecraft.getInstance());
            return (stand, partial, poses, buffers, light, overlay) -> {
                var state = stand.getBlockState();
                poses.pushPose();
                poses.translate(0.5, 0, 0.5);
                poses.mulPose(Axis.YP.rotationDegrees(-state.getValue(DisplayCase.FACING).toYRot()));
                renderer.draw(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), poses, buffers, light, overlay);
                if (!stand.item.isEmpty()) {
                    poses.translate(0, 0.75, 0);
                    poses.scale(0.4F, 0.4F, 0.4F);
                    ctx.getItemRenderer().renderStatic(stand.item, ItemDisplayContext.FIXED, light, overlay, poses, buffers, stand.getLevel(), 0);
                }
                poses.popPose();
            };
        }));
    }

    private void draw(String id, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.scale(1, -1, -1);
        stand.render(pose, buffers.getBuffer(RenderType.entityTranslucent(OasisBlocks.key("textures/block/" + id + ".png"))), light, overlay);
        pose.popPose();
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        draw(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), pose, buffers, light, overlay);
        pose.popPose();
    }
}
