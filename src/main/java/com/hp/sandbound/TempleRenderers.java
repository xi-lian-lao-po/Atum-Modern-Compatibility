package com.hp.sandbound;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.extensions.common.*;

final class TempleRenderers {
    static IClientItemExtensions itemRenderer() {
        return new IClientItemExtensions() {
            private Coffin model;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (model == null) model = new Coffin(Minecraft.getInstance());
                return model;
            }
        };
    }

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(TempleMobs.GUARD.get(), ctx -> new Armored<>(ctx, false, false));
            event.registerEntityRenderer(TempleMobs.ALLY_GUARD.get(), ctx -> new Armored<>(ctx, false, false));
            event.registerEntityRenderer(TempleMobs.WARDEN.get(), ctx -> new Armored<>(ctx, true, false));
            event.registerEntityRenderer(TempleMobs.ALLY_WARDEN.get(), ctx -> new Armored<>(ctx, true, false));
            event.registerEntityRenderer(TempleMobs.PHARAOH.get(), ctx -> new Armored<>(ctx, false, true));
            event.registerEntityRenderer(TempleMobs.ORB.get(), Orb::new);
            event.registerBlockEntityRenderer(Sarcophagus.TOMB.get(), ctx -> {
                var renderer = new Coffin(Minecraft.getInstance());
                return (box, delta, pose, buffers, light, overlay) -> {
                    var state = box.getBlockState();
                    if (state.getValue(ChestBlock.TYPE) == ChestType.RIGHT) return;
                    pose.pushPose();
                    pose.translate(0.5, 0, 0.5);
                    pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(ChestBlock.FACING).toYRot()));
                    pose.translate(-0.5, 0, 0);
                    renderer.draw(pose, buffers, light, overlay, box.getOpenNess(delta));
                    pose.popPose();
                };
            });
        });
    }

    private static final class Coffin extends BlockEntityWithoutLevelRenderer {
        private final ModelPart root;
        private static final ResourceLocation SKIN = OasisBlocks.key("textures/entity/chest/sarcophagus.png");
        Coffin(Minecraft client) {
            super(client.getBlockEntityRenderDispatcher(), client.getEntityModels());
            var mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("base", CubeListBuilder.create().texOffs(0,19)
                    .addBox(-15,0,-7,30,10,14), PartPose.ZERO);
            mesh.getRoot().addOrReplaceChild("cover", CubeListBuilder.create().texOffs(0,0)
                    .addBox(-15,0,0,30,5,14).texOffs(48,50).addBox(-14,5,1,28,1,12)
                    .texOffs(90,0).addBox(-12,6,3,8,1,8), PartPose.offset(0,9,-7));
            root = LayerDefinition.create(mesh,128,64).bakeRoot();
        }
        void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float open) {
            float t = 1-open;
            root.getChild("cover").xRot = -(1-t*t*t)*1.57F;
            root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, overlay);
        }
        @Override public void renderByItem(ItemStack stack, ItemDisplayContext view, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(0.5,0.2,0.5);
            pose.scale(0.6F,0.6F,0.6F);
            draw(pose,buffers,light,overlay,0);
            pose.popPose();
        }
    }

    private static final class Orb extends EntityRenderer<PharaohOrb> {
        Orb(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public ResourceLocation getTextureLocation(PharaohOrb orb) {
            return OasisBlocks.key("textures/entity/orb/orb_"+orb.god()+".png");
        }
        @Override protected int getBlockLightLevel(PharaohOrb orb, BlockPos pos) { return 15; }
        @Override public void render(PharaohOrb orb, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0,0.17,0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees((orb.tickCount+partial)*6));
            var out = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(orb)));
            for (int i=0; i<4; i++) {
                int u = i==1 || i==2 ? 1 : 0, v = i<2 ? 1 : 0;
                out.vertex(pose.last().pose(),(u-0.5F)*0.7F,(0.5F-v)*0.7F,0).color(255,255,255,255).uv(u,v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(pose.last().normal(),0,0,1).endVertex();
            }
            pose.popPose();
            super.render(orb,yaw,partial,pose,buffers,light);
        }
    }

    private static final class Armored<T extends Monster> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        Armored(EntityRendererProvider.Context ctx, boolean big, boolean pharaoh) {
            super(ctx, new HumanoidModel<T>(mesh(big,pharaoh)) {
                @Override public void setupAnim(T mob, float stride, float amount, float time, float yaw, float pitch) {
                    rightArmPose=mob.getMainHandItem().isEmpty()?ArmPose.EMPTY:ArmPose.ITEM;
                    leftArmPose=mob.getOffhandItem().isEmpty()?ArmPose.EMPTY:ArmPose.ITEM;
                    super.setupAnim(mob,stride,amount,time,yaw,pitch);
                    if (!big) return;
                    // 人形动画每帧都会重新设置肩、髋和头的位置，石像须在这之后恢复骨架间距。
                    head.setPos(0,-6,0);
                    hat.copyFrom(head);
                    body.y=-6;
                    float x=11*net.minecraft.util.Mth.cos(body.yRot);
                    float z=11*net.minecraft.util.Mth.sin(body.yRot);
                    rightArm.setPos(-x,-4,z);
                    leftArm.setPos(x,-4,-z);
                    rightLeg.setPos(-4,8,0);
                    leftLeg.setPos(4,8,0);
                }
            }, big ? 0.8F : 0.5F);
        }
        @Override protected void scale(T entity, PoseStack pose, float partial) {
            if (entity instanceof TempleMobs.Pharaoh) pose.scale(1.16F,1.16F,1.16F);
        }
        @Override public ResourceLocation getTextureLocation(T entity) {
            if (entity instanceof TempleMobs.Pharaoh boss) return OasisBlocks.key("textures/entity/pharaoh_"+boss.god()+".png");
            boolean big = ((TempleMobs.Guardian)entity).large();
            if (!big && entity.hasCustomName() && entity.getName().getString().equalsIgnoreCase("derp"))
                return OasisBlocks.key("textures/entity/stoneguard_derp.png");
            return OasisBlocks.key("textures/entity/"+(big?"stonewarden_":"stoneguard_")
                    +Math.floorMod(entity.getUUID().hashCode(),big?2:9)+".png");
        }
    }

    private static ModelPart mesh(boolean big, boolean pharaoh) {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var root = mesh.getRoot();
        if (big) {
            root.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
            root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-10,-6,8,10,8)
                    .texOffs(44,73).addBox(-1.5F,-5,-8,3,6,3),PartPose.offset(0,-6,0));
            root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,40).addBox(-9,0,-5.5F,18,7,11)
                    .texOffs(0,70).addBox(-4.5F,7,-3,9,5,6,new CubeDeformation(0,1,0)),PartPose.offset(0,-6,0));
            for (int side : new int[]{-1,1}) {
                String name = side < 0 ? "right_" : "left_";
                root.addOrReplaceChild(name+"leg",CubeListBuilder.create().texOffs(side<0?37:60,0)
                        .addBox(-3,0,-2.5F,6,16,5),PartPose.offset(4*side,8,0));
                root.addOrReplaceChild(name+"arm",CubeListBuilder.create().texOffs(60,side<0?21:58)
                        .addBox(-2,-2,-3,4,30,6),PartPose.offset(11*side,-4,0));
            }
        } else if (pharaoh) {
            root.getChild("body").addOrReplaceChild("robe",CubeListBuilder.create().texOffs(16,49)
                    .addBox(-4,0,-2,8,12,4,new CubeDeformation(0.27F)),PartPose.ZERO);
            root.getChild("body").addOrReplaceChild("mantle",CubeListBuilder.create().texOffs(0,76)
                    .addBox(-6,0,0,12,14,3),PartPose.offsetAndRotation(0,0,0.25F,0.10F,0,0));
            root.addOrReplaceChild("hat",CubeListBuilder.create().texOffs(32,0)
                    .addBox(-4,-8,-4,8,8,8,new CubeDeformation(0.22F)),PartPose.ZERO);
            for (int side : new int[]{-1,1}) {
                root.addOrReplaceChild(side<0?"right_leg":"left_leg",CubeListBuilder.create().texOffs(0,16)
                        .addBox(-1,0,-1,2,12,2),PartPose.offset(side*2,12,0));
                root.addOrReplaceChild(side<0?"right_arm":"left_arm",CubeListBuilder.create().texOffs(side<0?40:48,16)
                        .addBox(-1,-2,-1,2,12,2),PartPose.offset(side*5,2,0));
            }
        }
        return LayerDefinition.create(mesh,big?128:64,big?128:pharaoh?96:64).bakeRoot();
    }
}
