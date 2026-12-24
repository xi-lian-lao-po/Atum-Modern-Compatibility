package com.hp.sandbound;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;

final class Artifacts {
    static Item nebu() {
        return BuiltInRegistries.ITEM.get(OasisBlocks.key("nebu_ingot"));
    }

    static boolean stone(Entity entity) {
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return id.getNamespace().equals("atum") && (id.getPath().equals("stoneguard") || id.getPath().equals("stonewarden"));
    }

    static CompoundTag data(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().copy() : new CompoundTag();
    }

    static void define(Map<String, Supplier<Item>> entries) {
        for (var type : java.util.List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)) {
            String part = switch (type) {
                case HELMET -> "eyes";
                case CHESTPLATE -> "body";
                case LEGGINGS -> "legs";
                default -> "feet";
            };
            entries.put(part + "_of_atem", () -> new AtemArmor(type));
            entries.put((part.equals("eyes") ? "halo" : part) + "_of_ra", () -> new ArtifactArmor(God.RA, type));
        }
        Talismans.define(entries);
        DivineBow.define(entries);
        entries.put("tefnuts_call", StormSpear::new);
        entries.put("anputs_hunger", AnputsHungerItem::new);
        entries.put("anubis_wrath", AnubisWrathItem::new);
        entries.put("atems_bounty", AtemsBountyItem::new);
        entries.put("atems_homecoming", AtemsHomecomingItem::new);
        entries.put("atems_protection", AtemsProtectionItem::new);
        entries.put("atems_will", AtemsWillItem::new);
        entries.put("gebs_might", GebsMightItem::new);
        entries.put("gebs_toil", GebsToilItem::new);
        entries.put("gebs_undoing", GebsUndoingItem::new);
        entries.put("horus_ascension", HorusAscensionItem::new);
        entries.put("montus_strike", MontusStrikeItem::new);
        entries.put("nepthys_banishing", NepthysBanishingItem::new);
        entries.put("nuits_ire", NuitsIreItem::new);
        entries.put("nuits_quarter", NuitsQuarterItem::new);
        entries.put("osiris_blessing", OsirisBlessingItem::new);
        entries.put("ptahs_decadence", PtahsDecadenceItem::new);
        entries.put("seths_sting", SethsStingItem::new);
        entries.put("shus_exile", ShusExileItem::new);
    }
}
