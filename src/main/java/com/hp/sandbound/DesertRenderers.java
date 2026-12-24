package com.hp.sandbound;

import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BowItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;

final class DesertRenderers<T extends Monster> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
    private final ResourceLocation[] skins;

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            DivineArrow.ARROWS.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context ->
                    new net.minecraft.client.renderer.entity.ArrowRenderer<DivineArrow>(context) {
                        private final ResourceLocation texture = OasisBlocks.key("textures/arrow/arrow_" + kind + ".png");
                        @Override
                        public ResourceLocation getTextureLocation(DivineArrow entity) {
                            return texture;
                        }
                    }));
            event.registerEntityRenderer(StormSpear.TYPE.get(), EquipmentRenderer.FlyingSpear::new);
            event.registerEntityRenderer(DesertMobs.BONE.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
            event.registerEntityRenderer(DesertMobs.WARLORD.get(), c -> new DesertRenderers<>(c, "bandit_warlord", 8));
            event.registerEntityRenderer(DesertMobs.SERGEANT.get(), c -> new DesertRenderers<>(c, "sergeant", 1));
            event.registerEntityRenderer(DesertMobs.ASSASSIN.get(), c -> new DesertRenderers<>(c, "assassin", 1));
            event.registerEntityRenderer(DesertMobs.FORSAKEN.get(), c -> new DesertRenderers<>(c, "forsaken", 1));
            event.registerEntityRenderer(DesertMobs.WRAITH.get(), c -> new DesertRenderers<>(c, "wraith", 1));
            event.registerEntityRenderer(DesertMobs.STORM.get(), c -> new net.minecraft.client.renderer.entity.MobRenderer<Bonestorm,
                    net.minecraft.client.model.BlazeModel<Bonestorm>>(c, new net.minecraft.client.model.BlazeModel<>(c.bakeLayer(ModelLayers.BLAZE)),0.45F) {
                @Override public ResourceLocation getTextureLocation(Bonestorm mob) {
                    return OasisBlocks.key("textures/entity/bonestorm.png");
                }
            });
            event.registerEntityRenderer(DesertMobs.TARANTULA.get(), c -> new net.minecraft.client.renderer.entity.MobRenderer<TarantulaEntity,
                    net.minecraft.client.model.SpiderModel<TarantulaEntity>>(c, new net.minecraft.client.model.SpiderModel<>(c.bakeLayer(ModelLayers.SPIDER)),0.5F) {
                @Override public ResourceLocation getTextureLocation(TarantulaEntity mob) {
                    return OasisBlocks.key("textures/entity/tarantula.png");
                }
                @Override protected void scale(TarantulaEntity mob, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
                    pose.scale(0.62F,0.62F,0.62F);
                }
            });
            event.registerEntityRenderer(DesertMobs.MUMMY.get(), c -> new DesertRenderers<>(c, "mummy", 1));
            event.registerEntityRenderer(DesertMobs.BARBARIAN.get(), c -> new DesertRenderers<>(c, "barbarian", 8));
            event.registerEntityRenderer(DesertMobs.BRIGAND.get(), c -> new DesertRenderers<>(c, "brigand", 8));
            event.registerEntityRenderer(DesertMobs.NOMAD.get(), c -> new DesertRenderers<>(c, "nomad", 7));
        });
    }

    private DesertRenderers(EntityRendererProvider.Context context, String mob, int variants) {
        super(context, new HumanoidModel<T>(context.bakeLayer(mob.equals("forsaken") ? ModelLayers.SKELETON : ModelLayers.ZOMBIE)) {
            @Override
            public void setupAnim(T entity, float limb, float amount, float time, float yaw, float pitch) {
                rightArmPose = entity.getMainHandItem().getItem() instanceof BowItem && entity.isAggressive()
                        ? ArmPose.BOW_AND_ARROW : entity.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
                super.setupAnim(entity, limb, amount, time, yaw, pitch);
                if (entity instanceof MummyEntity) AnimationUtils.animateZombieArms(leftArm, rightArm, entity.isAggressive(), attackTime, time);
            }
        }, 0.5F);
        addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)),context.getModelManager()));
        skins = new ResourceLocation[variants];
        for (int i = 0; i < variants; i++) {
            skins[i] = OasisBlocks.key("textures/entity/" + mob + (variants > 1 ? "_" + i : "") + ".png");
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return skins[Math.floorMod(mob.getUUID().hashCode(), skins.length)];
    }
}
