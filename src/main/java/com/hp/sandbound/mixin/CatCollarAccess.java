package com.hp.sandbound.mixin;

import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Cat.class)
public interface CatCollarAccess {
    @org.spongepowered.asm.mixin.gen.Accessor("temptGoal")
    void atumModernCompat$tempt(net.minecraft.world.entity.ai.goal.TemptGoal goal);

    @Invoker("setCollarColor")
    void atumModernCompat$inheritCollar(DyeColor color);
}
