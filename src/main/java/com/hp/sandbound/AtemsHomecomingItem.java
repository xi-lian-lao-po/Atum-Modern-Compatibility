package com.hp.sandbound;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.Optional;

public class AtemsHomecomingItem extends Item implements IArtifact {

    private static final Logger LOGGER = LogUtils.getLogger();

    public AtemsHomecomingItem() {
        super(new Item.Properties().durability(20).rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.ATEM;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.UNBREAKING
                || enchantment == Enchantments.MENDING
                || enchantment == Enchantments.VANISHING_CURSE;
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Artifacts.nebu());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            BlockPos destination = recall(level, player);
            if (destination != null && !player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, e -> e.broadcastBreakEvent(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static BlockPos recall(Level level, Player player) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return null;
        }

        if (serverPlayer.getServer() == null) {
            LOGGER.debug("Atem homecoming skipped because the server instance is unavailable.");
            return null;
        }

        BlockPos respawnPosition = serverPlayer.getRespawnPosition();
        if (respawnPosition == null) {
            LOGGER.debug("Atem homecoming skipped because the player has no respawn position.");
            return null;
        }

        ServerLevel targetLevel = serverPlayer.getServer().getLevel(serverPlayer.getRespawnDimension());
        if (targetLevel == null) {
            LOGGER.debug("Atem homecoming skipped because the respawn dimension is unavailable: {}", serverPlayer.getRespawnDimension().location());
            return null;
        }

        Optional<Vec3> safePosition = Player.findRespawnPositionAndUseSpawnBlock(targetLevel, respawnPosition,
                serverPlayer.getRespawnAngle(), serverPlayer.isRespawnForced(), false);
        if (safePosition.isEmpty()) {
            LOGGER.debug("Atem homecoming skipped because the respawn position is obstructed: {}", respawnPosition);
            return null;
        }

        Vec3 sourcePosition = serverPlayer.position();
        Vec3 destination = safePosition.get();
        ServerLevel sourceLevel = serverPlayer.serverLevel();
        serverPlayer.teleportTo(
                targetLevel,
                destination.x,
                destination.y,
                destination.z,
                serverPlayer.getYRot(),
                serverPlayer.getXRot()
        );
        sourceLevel.playSound(null, sourcePosition.x, sourcePosition.y, sourcePosition.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        targetLevel.playSound(null, destination.x, destination.y, destination.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        return BlockPos.containing(destination.x, destination.y, destination.z);
    }
}
