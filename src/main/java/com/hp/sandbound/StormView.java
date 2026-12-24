package com.hp.sandbound;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;

final class StormView {
    private static final net.minecraftforge.common.ForgeConfigSpec.Builder BUILDER =
            new net.minecraftforge.common.ForgeConfigSpec.Builder();
    private static final net.minecraftforge.common.ForgeConfigSpec.BooleanValue FOG =
            BUILDER.define("environment.fogEnabled",true);
    static final net.minecraftforge.common.ForgeConfigSpec CONFIG = BUILDER.build();
    private static float strength;
    private static boolean protectedEyes;

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
            var game=Minecraft.getInstance();
            if (!DesertConfig.SPEC.isLoaded() || game.level==null || game.player==null || game.level.dimension()!=BasinPortal.ATUM) {
                strength=Sandstorm.visualTarget=0;
                return;
            }
            if (game.isPaused()) return;
            var head=BuiltInRegistries.ITEM.getKey(game.player.getItemBySlot(EquipmentSlot.HEAD).getItem());
            protectedEyes=head.getNamespace().equals("atum") && (head.getPath().startsWith("desert_helmet")
                    || head.getPath().equals("wanderer_helmet") || head.getPath().equals("eyes_of_atem"));
            float desired=game.level.canSeeSky(game.player.blockPosition().above()) ? Sandstorm.visualTarget : 0;
            strength=Mth.approach(strength,desired,0.025F);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.RenderFog event) -> {
            var game=Minecraft.getInstance();
            if (!DesertConfig.SPEC.isLoaded() || !CONFIG.isLoaded() || !FOG.get() || game.level==null || game.player==null
                    || game.level.dimension()!=BasinPortal.ATUM || event.getType()!=FogType.NONE
                    || event.getMode()!=FogRenderer.FogMode.FOG_TERRAIN) return;
            var pos=game.player.blockPosition();
            float density=0.05F;
            if (pos.getY()<=60) density+=(62-pos.getY())*0.00333F;
            if (game.level.getBiome(pos).is(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,OasisBlocks.key("oasis"))))
                density*=0.5F;
            var helmet=game.player.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.getItem() instanceof ArtifactArmor) density/=3.25F;
            else if (helmet.is(DesertFauna.item("wanderer_helmet"))) density/=2;
            if (pos.getY()>=55) density*=1+strength*DesertConfig.STORM_FOG.get()*(protectedEyes?0.4F:1);
            // 旧渲染器的指数雾换算成线性雾距离，保留原有失明、黑暗等更短的视距。
            float far=Math.min(event.getFarPlaneDistance(),3.0F/density);
            if (far<=0 || event.getFarPlaneDistance()<=far) return;
            event.setFarPlaneDistance(far);
            event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(),far*0.08F));
            event.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor event) -> {
            if (!DesertConfig.SPEC.isLoaded() || strength<=0 || event.getCamera().getFluidInCamera()!=FogType.NONE) return;
            float alpha=strength*(protectedEyes?0.25F:0.65F);
            event.setRed(Mth.lerp(alpha,event.getRed(),0.88F));
            event.setGreen(Mth.lerp(alpha,event.getGreen(),0.71F));
            event.setBlue(Mth.lerp(alpha,event.getBlue(),0.48F));
        });
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> {
            var game=Minecraft.getInstance();
            if (!DesertConfig.SPEC.isLoaded() || strength<=0 || game.level==null || !game.options.getCameraType().isFirstPerson()
                    || game.gameRenderer.getMainCamera().getFluidInCamera()!=FogType.NONE) return;
            var graphics=event.getGuiGraphics();
            int w=graphics.guiWidth(),h=graphics.guiHeight();
            float shade=DesertConfig.STORM_LIGHT.get()/100F;
            float alpha=strength*DesertConfig.STORM_ALPHA.get()/100F*(protectedEyes ? DesertConfig.HELMET_ALPHA.get()/100F : 1);
            float x=(game.level.getGameTime()%160)*w/160F;
            RenderSystem.enableBlend();
            try {
                graphics.setColor(shade,shade,shade,alpha);
                graphics.blit(OasisBlocks.key("textures/hud/sandstormoverlay.png"),0,0,-90,x,0,w,h,w,h);
                graphics.blit(OasisBlocks.key("textures/hud/sandstormwip.png"),0,0,-90,x*2,x*0.2F,w,h,w,h);
            } finally {
                graphics.setColor(1,1,1,1);
                RenderSystem.disableBlend();
            }
        });
    }
}
