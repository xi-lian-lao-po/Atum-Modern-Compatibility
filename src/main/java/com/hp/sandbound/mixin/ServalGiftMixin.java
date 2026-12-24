package com.hp.sandbound.mixin;

import com.hp.sandbound.ServalEntity;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.entity.animal.Cat$CatRelaxOnOwnerGoal")
abstract class ServalGiftMixin {
    @Shadow @Final private Cat cat;

    @Redirect(method = "giveMorningGift", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;CAT_MORNING_GIFT:Lnet/minecraft/resources/ResourceLocation;"))
    private net.minecraft.resources.ResourceLocation sandbound$gift( ) {
        return cat instanceof ServalEntity ? new ResourceLocation("atum", "gameplay/serval_morning_gift") : net.minecraft.world.level.storage.loot.BuiltInLootTables.CAT_MORNING_GIFT;
    }
}
