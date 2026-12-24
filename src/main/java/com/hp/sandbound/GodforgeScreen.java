package com.hp.sandbound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GodforgeScreen extends HeatScreen<GodforgeMenu> {

    public GodforgeScreen(GodforgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "godforge", 166);
    }

    @Override
    void renderProgress(GuiGraphics graphics, int amount) {
        flame(graphics, 57, 49, 13);
        progress(graphics, 80, 35, amount + 1, 24);
    }
}
