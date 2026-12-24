package com.hp.sandbound;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

final class ScrollRecipe extends CustomRecipe {
    static final RecipeSerializer<ScrollRecipe> SERIALIZER = new SimpleCraftingRecipeSerializer<>(ScrollRecipe::new);

    ScrollRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(net.minecraft.world.inventory.CraftingContainer input, Level level) {
        if (input.getWidth() != 3 || input.getHeight() != 3 || !input.getItem(4).is(Items.FILLED_MAP)) return false;
        var scroll = BuiltInRegistries.ITEM.get(OasisBlocks.key("scroll"));
        for (int slot = 0; slot < 9; slot++) {
            if (slot != 4 && !input.getItem(slot).is(scroll)) return false;
        }
        var map = MapItem.getSavedData(input.getItem(4), level);
        return map != null && !map.isExplorationMap() && map.scale < 4;
    }

    @Override
    public ItemStack assemble(net.minecraft.world.inventory.CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        var result = input.getItem(4).copyWithCount(1);
        result.getOrCreateTag().putInt("map_scale_direction", 1);
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
