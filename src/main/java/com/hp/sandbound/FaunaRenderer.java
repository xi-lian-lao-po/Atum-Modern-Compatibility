package com.hp.sandbound;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.item.*;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;

final class FaunaRenderer {
    private static ResourceLocation skin(String path) { return OasisBlocks.key("textures/entity/"+path+".png"); }

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(OasisVillager.MALE.get(), ctx -> new OasisVillagerRenderer(ctx,false));
            e.registerEntityRenderer(OasisVillager.FEMALE.get(), ctx -> new OasisVillagerRenderer(ctx,true));
            e.registerEntityRenderer(DesertFauna.CAMEL_SPIT.get(), LlamaSpitRenderer::new);
            e.registerEntityRenderer(DesertFauna.QUAIL_EGG.get(), ThrownItemRenderer::new);
            e.registerEntityRenderer(DesertFauna.DESERT_RABBIT.get(), ctx -> new RabbitRenderer(ctx) {
                @Override public ResourceLocation getTextureLocation(Rabbit animal) {
                    return skin("rabbit_"+switch (animal.getVariant()) {
                        case BROWN -> "sandy";
                        case WHITE -> "pale";
                        case BLACK -> "umber_dark";
                        case WHITE_SPLOTCHED -> "umber";
                        case GOLD -> "hazel";
                        default -> "iron";
                    });
                }
            });
            e.registerEntityRenderer(DesertFauna.SERVAL.get(), ctx -> new CatRenderer(ctx) {
                private final List<String> coats = List.of("black","white","white_spotted","beige","beige_spotted","azure");
                @Override public ResourceLocation getTextureLocation(Cat animal) {
                    return skin("serval/"+coats.get(((ServalEntity)animal).coat()));
                }
            });
            e.registerEntityRenderer(DesertFauna.DESERT_WOLF.get(), PackWolf::new);
            e.registerEntityRenderer(DesertFauna.CAMEL.get(), Dromedary::new);
            e.registerEntityRenderer(DesertFauna.QUAIL.get(), ctx -> new MobRenderer<QuailEntity,ChickenModel<QuailEntity>>(ctx,
                    new ChickenModel<>(bird()),0.22F) {
                @Override public ResourceLocation getTextureLocation(QuailEntity quail) { return skin("quail"); }
                @Override protected float getBob(QuailEntity quail,float delta) {
                    float wave=Mth.lerp(delta,quail.oFlap,quail.wingRotation);
                    return (1+Mth.sin(wave))*Mth.lerp(delta,quail.oFlapSpeed,quail.destPos);
                }
            });
            e.registerEntityRenderer(DesertFauna.SCARAB.get(), ctx -> new MobRenderer<ScarabEntity,Beetle>(ctx,new Beetle(),0.2F) {
                @Override public ResourceLocation getTextureLocation(ScarabEntity scarab) {
                    return skin(scarab.getVariant()==1 ? "scarab_golden" : "scarab");
                }
            });
        });
    }

    private static ResourceLocation armor(ItemStack stack,String animal) {
        if (stack.isEmpty()) return null;
        var name=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (name.getNamespace().equals("atum") && name.getPath().startsWith(animal+"_")) {
            var metal=name.getPath().substring(animal.length()+1).replace("_armor","");
            return skin("armor/"+animal+"_armor_"+metal);
        }
        return null;
    }

    private static final class PackWolf extends WolfRenderer {
        PackWolf(EntityRendererProvider.Context ctx) {
            super(ctx);
            addLayer(new RenderLayer<>(this) {
                @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, Wolf mob,
                        float limb, float amount, float partial, float age, float yaw, float pitch) {
                    if (mob.isInvisible() || !(mob instanceof DesertWolfEntity wolf)) return;
                    var body = armor(wolf.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST), "desert_wolf");
                    if (body != null) renderColoredCutoutModel(getParentModel(),body,pose,buffers,light,mob,1F,1F,1F);
                    if (wolf.isSaddled()) renderColoredCutoutModel(getParentModel(),skin("desert_wolf_saddle"),pose,buffers,light,mob,1F,1F,1F);
                }
            });
        }
        @Override protected void scale(Wolf mob, PoseStack pose,float partial) {
            float size=mob instanceof DesertWolfEntity wolf && wolf.isAlpha() ? 1.52F : 1.12F;
            pose.scale(size,size,size);
        }
        @Override public ResourceLocation getTextureLocation(Wolf wolf) {
            return skin(wolf.isAngry() ? "desert_wolf_angry" : "desert_wolf_tame");
        }
    }

    private static final class Dromedary extends MobRenderer<CamelEntity,LlamaModel<CamelEntity>> {
        Dromedary(EntityRendererProvider.Context ctx) {
            super(ctx,camelModel(camel()),0.75F);
            addLayer(new RenderLayer<>(this) {
                @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, CamelEntity camel,
                        float limb, float amount, float partial, float age, float yaw, float pitch) {
                    var stack=camel.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
                    if (camel.isInvisible()) return;
                    if (camel.rug()>=0) {
                        var decor=skin("camel_carpet/camel_carpet_"+DyeColor.byId(camel.rug()).getName());
                        renderColoredCutoutModel(getParentModel(),decor,pose,buffers,light,camel,1F,1F,1F);
                    }
                    if (stack.isEmpty()) return;
                    var texture=armor(stack,"camel");
                    if (stack.is(Items.IRON_HORSE_ARMOR)) texture=skin("armor/camel_armor_iron");
                    if (stack.is(Items.GOLDEN_HORSE_ARMOR)) texture=skin("armor/camel_armor_gold");
                    if (stack.is(Items.DIAMOND_HORSE_ARMOR)) texture=skin("armor/camel_armor_diamond");
                    if (texture!=null) renderColoredCutoutModel(getParentModel(),texture,pose,buffers,light,camel,1F,1F,1F);
                }
            });
        }
        @Override public ResourceLocation getTextureLocation(CamelEntity camel) {
            return skin("camel_"+(camel.hasCustomName() && "girafi".equalsIgnoreCase(camel.getName().getString()) ? "girafi" : Math.max(0,camel.coat())));
        }
    }

    private static LlamaModel<CamelEntity> camelModel(ModelPart root) {
        return new LlamaModel<>(root) {
            @Override public void setupAnim(CamelEntity mount,float stride,float amount,float tick,float yaw,float pitch) {
                super.setupAnim(mount,stride,amount,tick,yaw,pitch);
                root.getChild("body").getChild("saddle").visible=mount.isSaddled();
                root.getChild("left_chest").visible=!mount.isBaby() && mount.packed(true);
                root.getChild("right_chest").visible=!mount.isBaby() && mount.packed(false);
            }
        };
    }

    private static ModelPart camel() {
        var mesh=new MeshDefinition();
        var root=mesh.getRoot();
        root.addOrReplaceChild("head",CubeListBuilder.create()
                .texOffs(0,14).addBox(-3,-14,-3,6,14,6)
                .texOffs(0,0).addBox(-3,-12,-9,6,4,6)
                .texOffs(29,0).addBox(-3,-17,0,2,3,2)
                .texOffs(29,5).addBox(1,-17,0,2,3,2),PartPose.offset(0,6,-8));
        root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(29,0).addBox(-6,-10,-7,12,18,10)
                        .texOffs(74,0).addBox(-4,-6,3,8,12,3).texOffs(74,16).addBox(-3,-3,6,6,6,2),
                PartPose.offsetAndRotation(0,5,2,Mth.HALF_PI,0,0));
        root.getChild("body").addOrReplaceChild("saddle",CubeListBuilder.create().texOffs(100,48)
                .addBox(-5,-8,3,10,4,4),PartPose.ZERO);
        for(int side:new int[]{-1,1}) {
            String name=side<0 ? "right_" : "left_";
            root.addOrReplaceChild(name+"chest",CubeListBuilder.create().texOffs(45,side<0?28:41).addBox(-4,0,-1.5F,8,8,3),
                    PartPose.offsetAndRotation(side*7.5F,3,3,0,Mth.HALF_PI,0));
            for(boolean front:new boolean[]{true,false}) {
                root.addOrReplaceChild(name+(front?"front_leg":"hind_leg"),CubeListBuilder.create().texOffs(29,29)
                        .addBox(-2,0,-2,4,14,4),PartPose.offset(side*3.5F,10,front?-5:7));
            }
        }
        return LayerDefinition.create(mesh,128,64).bakeRoot();
    }

    private static ModelPart bird() {
        var mesh=new MeshDefinition();
        var root=mesh.getRoot();
        root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-1.5F,-5,-2,3,6,3), PartPose.offset(0,18,-2));
        root.addOrReplaceChild("beak",CubeListBuilder.create().texOffs(14,0).addBox(-1,-2.5F,-4,2,2,2), PartPose.offset(0,18,-2));
        root.addOrReplaceChild("red_thing",CubeListBuilder.create(),PartPose.ZERO);
        root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,10).addBox(-2.5F,-2,-3,5,5,6),PartPose.offset(0,18,0));
        for(int side:new int[]{-1,1}) {
            String name=side<0?"right_":"left_";
            root.addOrReplaceChild(name+"leg",CubeListBuilder.create().texOffs(0,21).addBox(-0.5F,0,0,1,3,1),PartPose.offset(side,21,0));
            root.addOrReplaceChild(name+"wing",CubeListBuilder.create().texOffs(24,14).addBox(-0.5F,0,-3,1,3,6),PartPose.offset(side*3,16,0));
        }
        return LayerDefinition.create(mesh,64,32).bakeRoot();
    }

    private static final class Beetle extends HierarchicalModel<ScarabEntity> {
        private final ModelPart model;
        private final ModelPart[] legs=new ModelPart[6];
        Beetle() {
            var mesh=new MeshDefinition();
            var root=mesh.getRoot();
            root.addOrReplaceChild("shell",CubeListBuilder.create().texOffs(0,5).addBox(-3,-4,-2,6,3,5)
                    .texOffs(0,0).addBox(-2,-3,-4,4,3,2),PartPose.offset(0,24,0));
            for (int i=0;i<6;i++) {
                int side=i%2==0?-1:1;
                root.addOrReplaceChild("foot"+i,CubeListBuilder.create().texOffs(0,14).addBox(side<0?-3:0,0,0,3,1,1),
                        PartPose.offsetAndRotation(side*2,22,(i/2)*2-2,0,0,side*0.32F));
            }
            model=LayerDefinition.create(mesh,64,32).bakeRoot();
            for (int i=0;i<6;i++) legs[i]=model.getChild("foot"+i);
        }
        @Override public ModelPart root() { return model; }
        @Override public void setupAnim(ScarabEntity entity,float limb,float amount,float age,float yaw,float pitch) {
            for(int i=0;i<6;i++) legs[i].yRot=Mth.cos(limb*1.5F+(i/2+i%2)*Mth.PI)*amount*0.65F;
        }
    }
}
