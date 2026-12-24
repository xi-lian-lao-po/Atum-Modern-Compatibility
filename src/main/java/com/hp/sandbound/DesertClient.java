package com.hp.sandbound;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

final class DesertClient {
    private static final int DRY_GRASS_COLOR = 0xC4AE91;

    static void register(IEventBus bus) {
        bus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(
                (state, level, pos, tint) -> level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos) : DRY_GRASS_COLOR,
                OasisBlocks.get("dry_grass"), OasisBlocks.get("tall_dry_grass")));
        bus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, tint) -> DRY_GRASS_COLOR,
                OasisBlocks.get("dry_grass"), OasisBlocks.get("tall_dry_grass")));
        DisplayRenderer.register(bus);
        StorageRenderer.register(bus);
        EquipmentRenderer.register(bus);
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(CamelGear.MENU.get(), CamelGearScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(WolfGear.MENU.get(), WolfGearScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(TempleTrap.MENU.get(), TrapScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(HeatWorks.KILN_MENU.get(), KilnScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(HeatWorks.FORGE_MENU.get(), GodforgeScreen::new);
        }));
        // 独立机器没有原版配方书页面，避免把机器配方列入普通工作台或熔炉。
        bus.addListener((net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent event) -> {
            event.registerRecipeCategoryFinder(KilnRecipe.TYPE, recipe -> net.minecraft.client.RecipeBookCategories.UNKNOWN);
            Workshop.SERIALIZERS.values().forEach(serializer ->
                    event.registerRecipeCategoryFinder(serializer.type, recipe -> net.minecraft.client.RecipeBookCategories.UNKNOWN));
        });
        QuernRenderer.register(bus);
        bus.addListener((net.minecraftforge.client.event.RegisterParticleProvidersEvent event) ->
                DesertLights.FLAMES.values().forEach(flame -> event.registerSpriteSet(flame, net.minecraft.client.particle.FlameParticle.Provider::new)));
        DesertRenderers.register(bus);
        TempleRenderers.register(bus);
        FaunaRenderer.register(bus);
        StormView.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ArtifactHints::tooltip);
    }
}
