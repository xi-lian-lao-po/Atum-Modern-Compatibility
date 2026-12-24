package com.hp.sandbound;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;

final class QuernRenderer {
    private static final net.minecraft.resources.ResourceLocation STONE = OasisBlocks.key("block/quern_stone");

    static void register(IEventBus bus) {
        bus.addListener((ModelEvent.RegisterAdditional e) -> e.register(STONE));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Workshop.MILL.get(),
                context -> (mill, partial, poses, buffers, light, overlay) -> {
                    var model = Minecraft.getInstance().getModelManager().getModel(STONE);
                    poses.pushPose();
                    poses.translate(0.5F, 0, 0.5F);
                    poses.mulPose(Axis.YP.rotationDegrees(mill.angle()));
                    poses.translate(-0.5F, 0, -0.5F);
                    context.getItemRenderer().renderModelLists(model, ItemStack.EMPTY, light, overlay, poses,
                            buffers.getBuffer(Sheets.solidBlockSheet()));
                    poses.popPose();
                }));
    }
}
