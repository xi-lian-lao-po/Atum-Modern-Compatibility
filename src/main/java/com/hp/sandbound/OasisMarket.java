package com.hp.sandbound;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.*;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.saveddata.maps.MapDecoration;

final class OasisMarket {
    private static final Map<String,List<VillagerTrades.ItemListing>> OFFERS = readRates();

    static VillagerTrades.ItemListing[] listings(String trade,int level) {
        return OFFERS.getOrDefault(trade+level,List.of()).toArray(VillagerTrades.ItemListing[]::new);
    }

    private static Item resolve(String id) {
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id))
                .orElseThrow(() -> new IllegalStateException("Unknown market item "+id));
    }

    private static Map<String,List<VillagerTrades.ItemListing>> readRates() {
        var rates = new HashMap<String,List<VillagerTrades.ItemListing>>();
        var stream=OasisMarket.class.getResourceAsStream("/atum_modern_compat/market.txt");
        if (stream == null) throw new IllegalStateException("Missing Atum market rates");
        try (var reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
            for (String line; (line=reader.readLine()) != null; ) {
                if (line.isBlank()) continue;
                var values=line.split(" ");
                var entries=rates.computeIfAbsent(values[0]+values[1],k -> new ArrayList<>());
                int price=Integer.parseInt(values[3]), amount=Integer.parseInt(values[4]);
                int uses=Integer.parseInt(values[5]), xp=Integer.parseInt(values[6]);
                float markup=Float.parseFloat(values[7]);
                Item second=values[8].equals("-") ? null : resolve(values[8]);
                int units=Integer.parseInt(values[9]);
                for(int i=10; i<values.length; i++) {
                    entries.add(rate(values[2],values[i],price,amount,uses,xp,markup,second,units));
                }
            }
        } catch (IOException error) { throw new UncheckedIOException(error); }
        return Map.copyOf(rates);
    }

    private static VillagerTrades.ItemListing rate(String action,String id,int price,int amount,int uses,int xp,
                                                   float markup,Item second,int units) {
        Item coin=resolve("atum:coin_gold");
        Item item=action.equals("stew") ? Items.SUSPICIOUS_STEW : resolve(id);
        if (action.equals("buy")) {
            return (seller,rng) -> new MerchantOffer(new ItemStack(item,amount),new ItemStack(coin,price),uses,xp,markup);
        }
        // 先由当前世界的注册表生成附魔、药效和地图，再按金币价格及第二种材料组装交易。
        VillagerTrades.ItemListing factory=switch (action) {
            case "sell" -> null;
            case "dye" -> new VillagerTrades.DyedArmorForEmeralds(item,price,uses,xp);
            case "book" -> new VillagerTrades.EnchantBookForEmeralds(xp);
            case "enchant" -> new VillagerTrades.EnchantedItemForEmeralds(item,price,uses,xp,markup);
            case "potion" -> new VillagerTrades.TippedArrowForItemsAndEmeralds(second,units,item,amount,price,uses,xp);
            case "map" -> new VillagerTrades.TreasureMapForEmeralds(price,TagKey.create(Registries.STRUCTURE,
                    OasisBlocks.key("pyramid")),"filled_map.atum:pyramid",MapDecoration.Type.TARGET_X,uses,xp);
            case "stew" -> new VillagerTrades.SuspiciousStewForEmerald(
                    BuiltInRegistries.MOB_EFFECT.getOptional(new ResourceLocation(id)).orElseThrow(),amount,xp);
            default -> throw new IllegalArgumentException(action);
        };
        return (seller,rng) -> {
            int cost=price;
            ItemStack result;
            if (factory==null) result=new ItemStack(item,amount);
            else {
                var generated=factory.getOffer(seller,rng);
                if (generated==null) return null;
                result=generated.assemble();
                if (action.equals("book") || action.equals("enchant")) cost=generated.getBaseCostA().getCount();
            }
            return new MerchantOffer(new ItemStack(coin,cost),second == null ? ItemStack.EMPTY : new ItemStack(second,units),result,uses,xp,markup);
        };
    }
}
