package com.hp.sandbound;

import java.util.EnumMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

final class DivineArmorModels implements IClientItemExtensions {
    private final EnumMap<EquipmentSlot,HumanoidModel<?>> cache=new EnumMap<>(EquipmentSlot.class);

    @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer,ItemStack stack,
                                                            EquipmentSlot slot,HumanoidModel<?> original) {
        return cache.computeIfAbsent(slot,DivineArmorModels::bake);
    }

    private static HumanoidModel<?> bake(EquipmentSlot slot) {
        // 两套神器的原图都是 64×96，腿部与鞋面各自占用独立区域。
        boolean leggings=slot==EquipmentSlot.LEGS;
        var padding=new CubeDeformation(leggings?0.38F:0.74F);
        var mesh=HumanoidModel.createMesh(padding,0);
        var root=mesh.getRoot();
        root.addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
        if (slot==EquipmentSlot.HEAD) {
            root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0)
                    .addBox(-4,-8,-4,8,8,8,padding)
                    .texOffs(32,0).addBox(-4.5F,-8.5F,-4.5F,9,6,7,new CubeDeformation(0.43F))
                    .texOffs(34,52).addBox(-1.5F,-10.5F,-5.2F,3,5,1),PartPose.ZERO);
        }
        if (slot==EquipmentSlot.CHEST) {
            root.getChild("body").addOrReplaceChild("collar",CubeListBuilder.create().texOffs(32,32)
                    .addBox(-5,-1,-3,10,3,6,new CubeDeformation(0.12F)),PartPose.ZERO);
            for(int side:new int[]{-1,1}) {
                var arm=root.getChild(side<0?"right_arm":"left_arm");
                arm.addOrReplaceChild("pauldron",CubeListBuilder.create().texOffs(40,36)
                        .addBox(side<0?-4:-2,-3,-3,6,4,6,new CubeDeformation(0.1F)),PartPose.ZERO);
            }
        }
        if (leggings || slot==EquipmentSlot.FEET) {
            for (int side:new int[]{-1,1}) {
                var leg=CubeListBuilder.create().texOffs(0,leggings?16:76);
                if (side>0) leg.mirror();
                if (leggings) leg.addBox(-2,0,-2,4,12,4,padding);
                else leg.addBox(-2,6,-2,4,6,4,padding).texOffs(0,88).addBox(-2,10,-4,4,2,5,new CubeDeformation(0.5F));
                root.addOrReplaceChild(side<0?"right_leg":"left_leg",leg,PartPose.offset(1.9F*side,12,0));
            }
            if (leggings) root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(16,32)
                    .addBox(-4,0,-2,8,12,4,padding),PartPose.ZERO);
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh,64,96).bakeRoot());
    }
}
