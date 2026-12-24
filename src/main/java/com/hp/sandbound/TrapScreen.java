package com.hp.sandbound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

final class TrapScreen extends AbstractContainerScreen<TempleTrap.TrapMenu> {
    private static final ResourceLocation TEXTURE = OasisBlocks.key("textures/gui/trap.png");

    TrapScreen(TempleTrap.TrapMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 133;
        inventoryLabelY = 40;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int burn = menu.gauge.get();
        if (burn > 0) graphics.blit(TEXTURE, leftPos + 80, topPos + 15 - burn, 176, 12 - burn, 14, burn + 1);
    }
}
