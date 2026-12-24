package com.hp.sandbound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class WolfGearScreen extends AbstractContainerScreen<WolfGear> {
    WolfGearScreen(WolfGear menu, Inventory inventory, Component title) { super(menu,inventory,title); }
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY) {
        graphics.blit(OasisBlocks.key("textures/gui/desert_wolf.png"),leftPos,topPos,0,0,imageWidth,imageHeight);
        if (minecraft.level != null && minecraft.level.getEntity(menu.entity.get()) instanceof DesertWolfEntity wolf) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,leftPos+52,topPos+70,23,leftPos+52-mouseX,topPos+40-mouseY,wolf);
        }
    }
}
