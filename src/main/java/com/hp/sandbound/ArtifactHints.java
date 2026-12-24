package com.hp.sandbound;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

final class ArtifactHints {
    static void tooltip(ItemTooltipEvent event) {
        var stack=event.getItemStack();
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("atum")) return;
        String prefix="atum."+id.getPath()+".tooltip.";
        boolean wrath=stack.getItem() instanceof AnubisWrathItem;
        if (!wrath && !I18n.exists(prefix+"title")) return;
        var lines=event.getToolTip();
        if (wrath) lines.add(Component.translatable(prefix+"kills",AnubisWrathItem.getSouls(stack)).withStyle(ChatFormatting.DARK_AQUA));
        if (!Screen.hasShiftDown()) {
            lines.add(Component.translatable("atum.tooltip.shift").withStyle(ChatFormatting.GRAY));
            return;
        }
        for (String effect:wrath ? new String[]{"soul_drinker","soul_unraveler"} : new String[]{"title"}) {
            lines.add(Component.translatable(prefix+effect).withStyle(ChatFormatting.GOLD));
            for (int i=1;i<=5;i++) {
                String key=prefix+"line"+i+(wrath?"."+effect:"");
                if (!I18n.exists(key)) break;
                lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
