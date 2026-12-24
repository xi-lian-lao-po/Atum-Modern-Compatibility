package com.hp.sandbound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class CamelGearScreen extends AbstractContainerScreen<CamelGear> {
    CamelGearScreen(CamelGear menu, Inventory inventory, Component title) {
        super(menu,inventory,title);
        imageHeight = 236;
        inventoryLabelY = 142;
    }

    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY) {
        var texture = OasisBlocks.key("textures/gui/camel.png");
        graphics.blit(texture,leftPos,topPos,0,0,imageWidth,imageHeight);
        for (int side=0; side<2; side++)
            if (menu.hasBox(side)) graphics.blit(texture,leftPos+7+90*side,topPos+85,imageWidth,0,72,54);
        if (minecraft.level != null && minecraft.level.getEntity(menu.entityId()) instanceof CamelEntity mount)
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,leftPos+88,topPos+59,17,leftPos+88-mouseX,topPos+30-mouseY,mount);
    }
}
