package com.hp.sandbound;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

public final class GebsUndoingItem extends PickaxeItem implements IArtifact {

    public GebsUndoingItem() {
        super(NebuArtifactTier.INSTANCE, 2, -2.8F, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.GEB;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        return toolAction == ToolActions.AXE_DIG || super.canPerformAction(stack, toolAction);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) ? 11.0F : super.getDestroySpeed(stack, state);
    }
}
