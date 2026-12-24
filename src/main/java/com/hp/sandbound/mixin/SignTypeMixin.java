package com.hp.sandbound.mixin;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityType.class)
abstract class SignTypeMixin {
    @Inject(method = "isValid", at = @At("RETURN"), cancellable = true)
    private void sandbound$allowSigns(BlockState state, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValue() || (Object)this != BlockEntityType.SIGN) return;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if ("atum".equals(id.getNamespace()) && switch (id.getPath()) {
            case "palm_sign", "palm_wall_sign", "deadwood_sign", "deadwood_wall_sign" -> true;
            default -> false;
        }) result.setReturnValue(true);
    }
}
