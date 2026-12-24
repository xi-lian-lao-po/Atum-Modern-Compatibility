package com.hp.sandbound;

import java.util.EnumMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio;

final class CurioLink {
    static void register() {
        MinecraftForge.EVENT_BUS.addListener((DropRulesEvent event) -> {
            if (event.getEntity() instanceof Player player && Talismans.saved(player)) {
                event.addOverride(stack -> true, ICurio.DropRule.ALWAYS_KEEP);
            }
        });
    }

    static void collect(Player player, EnumMap<God, ItemStack> charms) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) Talismans.collect(equipped.getStackInSlot(i), charms);
        });
    }
}
