package com.hp.sandbound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class KilnScreen extends HeatScreen<KilnMenu> {

    public KilnScreen(KilnMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "kiln", 192);
    }

    @Override
    void renderProgress(GuiGraphics graphics, int amount) {
        flame(graphics, 37, 44, 12);
        progress(graphics, 78, 52, 19, amount);
    }
}
