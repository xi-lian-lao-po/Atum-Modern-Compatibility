package com.hp.sandbound;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

final class MillRecipe extends SingleItemRecipe {
    final int units;
    final int rotations;

    MillRecipe(ResourceLocation id, Serializer owner, Ingredient input, int units, int rotations, ItemStack result) {
        super(owner.type, owner, id, "", input, result);
        this.units = units;
        this.rotations = rotations;
    }

    @Override
    public boolean matches(net.minecraft.world.Container input, Level level) {
        return ingredient.test(input.getItem(0));
    }

    static final class Serializer implements RecipeSerializer<MillRecipe> {
        final RecipeType<MillRecipe> type;
        Serializer(String name) {
            type = RecipeType.simple(OasisBlocks.key(name));
        }

        @Override public MillRecipe fromJson(ResourceLocation id, JsonObject json) {
            var input = Ingredient.fromJson(json.get("ingredient"));
            int units = GsonHelper.getAsInt(json, "units", 1);
            int rotations = GsonHelper.getAsInt(json, "rotations");
            var output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            if (units < 1 || units > 64 || rotations < 1 || rotations > 1024 || output.isEmpty()) {
                throw new com.google.gson.JsonSyntaxException("Invalid mill recipe " + id);
            }
            return new MillRecipe(id, this, input, units, rotations, output);
        }

        @Override public MillRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new MillRecipe(id, this, Ingredient.fromNetwork(buf), buf.readVarInt(), buf.readVarInt(), buf.readItem());
        }

        @Override public void toNetwork(FriendlyByteBuf buf, MillRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeVarInt(recipe.units);
            buf.writeVarInt(recipe.rotations);
            buf.writeItem(recipe.result);
        }
    }
}
