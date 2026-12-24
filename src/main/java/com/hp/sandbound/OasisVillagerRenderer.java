package com.hp.sandbound;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

final class OasisVillagerRenderer extends HumanoidMobRenderer<OasisVillager,PlayerModel<OasisVillager>> {
    private static final List<String> BADGES=List.of("gold","sapphire","ruby","emerald","diamond");
    private static final List<String> CLOTHES=List.of("alchemist","armorer","butcher","cartographer","curator","farmer",
            "fletcher","glassblower","hunter","librarian","mason","nitwit","tailor","toolsmith","weaponsmith");

    OasisVillagerRenderer(EntityRendererProvider.Context ctx,boolean slim) {
        super(ctx,new PlayerModel<>(ctx.bakeLayer(slim?ModelLayers.PLAYER_SLIM:ModelLayers.PLAYER),slim),0.45F);
        addLayer(new RenderLayer<>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers,int light,OasisVillager person,
                                         float walk,float amount,float partial,float time,float yaw,float pitch) {
                String job=person.job();
                if (person.isInvisible() || person.isBaby() || !CLOTHES.contains(job)) return;
                var clothes=OasisBlocks.key("textures/entity/villager/profession/"+person.sex()+"/"+job+".png");
                renderColoredCutoutModel(getParentModel(),clothes,pose,buffers,light,person,1F,1F,1F);
                if (!job.equals("nitwit")) {
                    var rank=BADGES.get(net.minecraft.util.Mth.clamp(person.getVillagerData().getLevel()-1,0,4));
                    var badge=OasisBlocks.key("textures/entity/villager/profession_level/"+rank+".png");
                    renderColoredCutoutModel(getParentModel(),badge,pose,buffers,light,person,1F,1F,1F);
                }
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(OasisVillager person) {
        int look=1+Math.floorMod(person.getUUID().hashCode(),18);
        return OasisBlocks.key("textures/entity/villager/human/"+person.sex()+"_"+look+".png");
    }
}
