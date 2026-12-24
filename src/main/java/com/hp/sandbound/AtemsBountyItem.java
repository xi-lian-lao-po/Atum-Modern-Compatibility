package com.hp.sandbound;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public class AtemsBountyItem extends FishingRodItem implements IArtifact {

    public static net.minecraft.resources.ResourceLocation fishingTable(Level level, ItemStack rod, net.minecraft.resources.ResourceLocation original) {
        if (level.dimension() != BasinPortal.ATUM) return original;
        return OasisBlocks.key(rod.getItem() instanceof AtemsBountyItem
                ? "gameplay/fishing/atems_bounty_fish" : "gameplay/fishing");
    }

    public AtemsBountyItem() {
        super(new Item.Properties().durability(100).rarity(Rarity.RARE));
    }

    @Override
    public God getGod() {
        return God.ATEM;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Artifacts.nebu());
    }
}
