package com.hp.sandbound;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;

final class KilnRecipe extends AbstractCookingRecipe {
    static final RecipeType<KilnRecipe> TYPE = RecipeType.simple(OasisBlocks.key("kiln"));
    static final RecipeSerializer<KilnRecipe> SERIALIZER = new SimpleCookingSerializer<>(KilnRecipe::new, 75);

    KilnRecipe(net.minecraft.resources.ResourceLocation id, String group, CookingBookCategory category, Ingredient input, ItemStack output, float experience, int time) {
        super(TYPE, id, group, category, input, output, experience, time);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(OasisBlocks.get("kiln"));
    }
}
