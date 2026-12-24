package com.hp.sandbound;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

public abstract class NuitsKhopeshItem extends SwordItem {

    protected NuitsKhopeshItem() {
        super(NebuArtifactTier.INSTANCE, 3, -2.6F, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return isOffhandMode(stack) ? 72000 : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.OFF_HAND) {
            stack.getOrCreateTag().putBoolean("is_offhand", true);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        stack.getOrCreateTag().putBoolean("is_offhand", false);
        return super.use(level, player, hand);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction toolAction) {
        if (isOffhandMode(stack) && toolAction == ToolActions.SHIELD_BLOCK) {
            return true;
        }
        return super.canPerformAction(stack, toolAction);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!level.isClientSide && isOffhandMode(stack)) {
            NuitsArtifactEvents.markBlocking(entity);
        }
        super.onUseTick(level, entity, stack, remainingUseDuration);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
        NuitsArtifactEvents.clearBlocking(entity);
        super.releaseUsing(stack, level, entity, timeCharged);
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        NuitsArtifactEvents.clearBlocking(entity);
        super.onStopUsing(stack, entity, count);
    }

    private static boolean isOffhandMode(ItemStack stack) {
        return Artifacts.data(stack).getBoolean("is_offhand");
    }
}
