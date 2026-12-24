package com.hp.sandbound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

abstract class HeatScreen<M extends HeatMenu> extends AbstractContainerScreen<M> {
    private final ResourceLocation texture;

    HeatScreen(M menu, Inventory inventory, Component title, String name, int height) {
        super(menu, inventory, title);
        texture = new ResourceLocation("atum", "textures/gui/" + name + ".png");
        imageHeight = height;
        inventoryLabelY = height - 94;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    protected final void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        renderProgress(graphics, menu.getCookProgressionScaled());
    }

    abstract void renderProgress(GuiGraphics graphics, int progress);

    // 火焰由下向上裁切。两个界面使用不同的火焰底边和纹理起点。
    final void flame(GuiGraphics graphics, int x, int bottom, int sourceBottom) {
        if (!menu.isBurning()) return;
        int height = menu.getBurnProgressionScaled();
        graphics.blit(texture, leftPos + x, topPos + bottom - height, 176, sourceBottom - height, 14, height + 1);
    }

    final void progress(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width > 0 && height > 0) graphics.blit(texture, leftPos + x, topPos + y, 176, 14, width, height);
    }
}
