package com.hp.sandbound.mixin;

import com.hp.sandbound.Talismans;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerEquipmentMixin {
    // 这里已经通过死亡事件和保留物品规则。其他模组取消死亡时不会走到此处。
    @Inject(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;destroyVanishingCursedItems()V"))
    private void sandbound$protectEquipment(CallbackInfo callback) {
        if ((Object) this instanceof ServerPlayer player) Talismans.protectEquipment(player);
    }
}
