package com.hp.sandbound.mixin;

import com.hp.sandbound.AtemsBountyItem;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
abstract class FishingTableMixin {
    // 在原版抽取前选表，保留鱼竿耐久、附魔、经验和其他模组的取消事件。
    @Redirect(method = "retrieve", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;FISHING:Lnet/minecraft/resources/ResourceLocation;"))
    private net.minecraft.resources.ResourceLocation sandbound$catch(ItemStack rod) {
        return AtemsBountyItem.fishingTable(((FishingHook)(Object)this).level(), rod, net.minecraft.world.level.storage.loot.BuiltInLootTables.FISHING);
    }
}
