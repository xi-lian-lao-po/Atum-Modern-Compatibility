package com.hp.sandbound;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.extensions.common.*;

final class EquipmentRenderer extends BlockEntityWithoutLevelRenderer {
    private final ShieldModel brigand = shield("brigand_shield");
    private final ShieldModel stone = shield("stoneguard_shield");
    private final ShieldModel atem = shield("atems_protection");
    private final TridentModel spear;

    private EquipmentRenderer(Minecraft client) {
        super(client.getBlockEntityRenderDispatcher(), client.getEntityModels());
        spear = spearModel();
    }

    private static ShieldModel shield(String name) {
        var mesh = new MeshDefinition();
        var plate = CubeListBuilder.create();
        boolean divine = name.equals("atems_protection");
        // 盾面按纹理的横条排列，自两端向中心逐级加宽。
        for (int i = 0; i < 4; i++) {
            int width = 6 + 2 * i;
            plate.texOffs(0, 2 + 2 * i).addBox(-width / 2F, -6 + i, -2, width, 1, 1);
            plate.texOffs(0, 22 - 2 * i).addBox(-width / 2F, 5 - i, -2, width, 1, 1);
        }
        plate.texOffs(0, 10).addBox(-5, -2, -2, 10, 4, 1);
        if (divine) {
            plate.texOffs(0, 24).addBox(-2, -2, -3, 4, 4, 1);
        } else {
            plate.texOffs(22, 10).addBox(-6, -2, -2, 1, 4, 1)
                    .texOffs(22, 10).mirror().addBox(5, -2, -2, 1, 4, 1).mirror(false);
        }
        if (name.equals("stoneguard_shield")) {
            plate.texOffs(0, 25).addBox(-2, -2, -4, 4, 4, 2);
            for (int side : new int[]{-1, 1})
                plate.texOffs(22, 23).addBox(side * 4 - 1, -3, -3, 2, 6, 2);
        }
        mesh.getRoot().addOrReplaceChild("plate", plate, PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("handle", CubeListBuilder.create()
                .texOffs(20, 0).addBox(-1, -2, 1, 2, 4, 1)
                .texOffs(26, 2).addBox(-0.5F, -2, -1, 1, 1, 2)
                .texOffs(26, 2).addBox(-0.5F, 1, -1, 1, 1, 2), PartPose.ZERO);
        return new ShieldModel(LayerDefinition.create(mesh, 32, 32).bakeRoot());
    }

    private static TridentModel spearModel() {
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("shaft", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.5F, 2, -0.5F, 1, 25, 1)
                .texOffs(4, 0).addBox(-1.5F, -2, -0.5F, 3, 4, 1)
                .texOffs(12, 0).addBox(-2.5F, -4, -0.5F, 1, 4, 1)
                .texOffs(16, 0).addBox(-0.5F, -6, -0.5F, 1, 4, 1)
                .texOffs(20, 0).addBox(1.5F, -4, -0.5F, 1, 4, 1), PartPose.ZERO);
        return new TridentModel(LayerDefinition.create(mesh, 32, 32).bakeRoot());
    }

    static final class FlyingSpear extends EntityRenderer<StormSpear.Flight> {
        private final TridentModel spear = spearModel();

        FlyingSpear(EntityRendererProvider.Context context) { super(context); }

        @Override public ResourceLocation getTextureLocation(StormSpear.Flight entity) {
            return OasisBlocks.key("textures/entity/tefnuts_call.png");
        }

        @Override public void render(StormSpear.Flight entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, entity.yRotO, entity.getYRot()) - 90));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, entity.xRotO, entity.getXRot()) + 90));
            var vertices = ItemRenderer.getFoilBufferDirect(buffers, spear.renderType(getTextureLocation(entity)), false, entity.isFoil());
            spear.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            pose.popPose();
            super.render(entity, yaw, partial, pose, buffers, light);
        }
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(OasisBlocks.key(name));
    }

    static IClientItemExtensions itemRenderer() {
        return new IClientItemExtensions() {
            private EquipmentRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new EquipmentRenderer(Minecraft.getInstance());
                return renderer;
            }
        };
    }

    static void register(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(EquipmentRenderer::properties));
    }

    private static void properties() {
        PalmWork.WOODS.values().forEach(Sheets::addWoodType);
        for (var id : FieldSupplies.ITEMS.keySet()) {
            var item = item(id);
            if (item instanceof BowItem) {
                int speed = item instanceof DivineBow bow ? bow.chargeMultiplier() : 1;
                ItemProperties.register(item, new ResourceLocation("pull"), (stack, world, user, seed) ->
                        user != null && user.getUseItem() == stack ? (stack.getUseDuration() - user.getUseItemRemainingTicks()) * speed / 20F : 0);
                ItemProperties.register(item, new ResourceLocation("pulling"), (stack, world, user, seed) ->
                        user != null && user.getUseItem() == stack ? 1 : 0);
            }
            if (item instanceof ShieldItem || item instanceof NuitsKhopeshItem || item instanceof StormSpear) {
                ItemProperties.register(item, new ResourceLocation(item instanceof StormSpear ? "throwing" : "blocking"),
                        (stack, world, user, seed) -> user != null && user.getUseItem() == stack ? 1 : 0);
            }
        }
        ItemProperties.register(item("anubis_wrath"), new ResourceLocation("tier"),
                (stack, world, user, seed) -> AnubisWrathItem.getTier(stack));
        ItemProperties.register(item("atems_bounty"), new ResourceLocation("cast"),
                (stack, world, user, seed) -> user instanceof Player player && player.fishing != null &&
                        (player.getMainHandItem() == stack || player.getOffhandItem() == stack
                                && !(player.getMainHandItem().getItem() instanceof FishingRodItem)) ? 1 : 0);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        boolean isShield = stack.getItem() instanceof ShieldItem;
        String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        Model model = switch (name) {
            case "brigand_shield" -> brigand;
            case "stoneguard_shield" -> stone;
            case "atems_protection" -> atem;
            default -> spear;
        };
        var texture = OasisBlocks.key("textures/" + (isShield ? "shield/" : "entity/") + name + ".png");
        var vertices = ItemRenderer.getFoilBufferDirect(buffers, model.renderType(texture), isShield, stack.hasFoil());
        pose.pushPose();
        pose.scale(1, -1, -1);
        model.renderToBuffer(pose, vertices, light, overlay, 1, 1, 1, 1);
        pose.popPose();
    }
}
