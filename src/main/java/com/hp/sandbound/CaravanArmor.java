package com.hp.sandbound;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;

final class CaravanArmor {
    static final List<String> SETS = List.of("mummy", "wanderer", "desert_iron", "desert_gold", "desert_diamond");

    static void define(Map<String, Supplier<Item>> items) {
        for (String name : SETS) {
            var material = material(name);
            for (var type : List.of(Type.HELMET, Type.CHESTPLATE, Type.LEGGINGS, Type.BOOTS)) {
                String piece = switch (type) {
                    case HELMET -> "helmet";
                    case CHESTPLATE -> "chest";
                    case LEGGINGS -> "legs";
                    case BOOTS -> "boots";
                    default -> throw new IllegalArgumentException();
                };
                String id = name.startsWith("desert_") ? "desert_" + piece + name.substring(6) : name + "_" + piece;
                items.put(id, () -> {
                    var props = new Item.Properties().durability(durability(name, type));
                    if (!name.equals("mummy")) return new Dyed(material, type, props);
                    return new ArmorItem(material, type, props);
                });
            }
        }
    }

    private static final class Dyed extends ArmorItem implements DyeableLeatherItem {
        Dyed(ArmorMaterial material, Type type, Properties properties) { super(material, type, properties); }
        @Override public int getColor(ItemStack stack) {
            return hasCustomColor(stack) ? DyeableLeatherItem.super.getColor(stack) : 0xe2e5e5;
        }
    }

    static ArmorMaterial material(String name) {
        var base = switch (name) {
            case "desert_gold" -> ArmorMaterials.GOLD;
            case "desert_iron" -> ArmorMaterials.IRON;
            case "desert_diamond" -> ArmorMaterials.DIAMOND;
            default -> null;
        };
        boolean mummy = name.equals("mummy");
        boolean divine = name.equals("atem") || name.equals("ra");
        return new ArmorMaterial() {
            public String getName() { return "atum:" + name + "_armor"; }
            public int getDurabilityForType(Type type) {
                if (!divine) return durability(name, type);
                return switch (type) {
                    case HELMET -> 481;
                    case CHESTPLATE -> 555;
                    case LEGGINGS -> 592;
                    case BOOTS -> 407;
                };
            }
            public int getDefenseForType(Type type) {
                if (base != null) return base.getDefenseForType(type);
                return switch (type) {
                    case HELMET, BOOTS -> divine ? 3 : 1;
                    case CHESTPLATE -> divine ? 6 : 2;
                    case LEGGINGS -> divine ? 8 : mummy ? 2 : 3;
                };
            }
            public int getEnchantmentValue() { return base != null ? base.getEnchantmentValue() : divine ? 25 : mummy ? 12 : 14; }
            public net.minecraft.sounds.SoundEvent getEquipSound() {
                return base != null ? base.getEquipSound() : divine ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_LEATHER;
            }
            public Ingredient getRepairIngredient() {
                if (base != null) return base.getRepairIngredient();
                if (divine) return Ingredient.of(Artifacts.nebu());
                return Ingredient.of(BuiltInRegistries.ITEM.get(OasisBlocks.key(mummy ? "cloth_scrap" : "linen_cloth")));
            }
            public float getToughness() { return base != null ? base.getToughness() : divine ? 3 : 0; }
            public float getKnockbackResistance() { return base != null ? base.getKnockbackResistance() : 0; }
        };
    }

    private static int baseDurability(Type type) {
        return ArmorMaterials.IRON.getDurabilityForType(type) / 15;
    }

    private static int durability(String name, Type type) {
        return switch (name) {
            case "desert_iron" -> baseDurability(type) * 15 * 110 / 100;
            case "desert_gold" -> baseDurability(type) * 7 * 120 / 100;
            case "desert_diamond" -> baseDurability(type) * 33 * 115 / 100;
            case "mummy" -> switch (type) {
                case HELMET -> 40;
                case CHESTPLATE -> 52;
                case LEGGINGS -> 48;
                default -> 44;
            };
            default -> type == Type.HELMET ? 70 : baseDurability(type) * 10;
        };
    }

    static void textures(Map<String, byte[]> source, Map<String, byte[]> output) {
        for (String name : List.of("ra", "atem")) {
            String base = "textures/models/armor/" + name + "_armor";
            var bytes = source.get("assets/atum/" + base + ".png");
            for (int layer = 1; layer <= 2; layer++) output.put(base + "_layer_" + layer + ".png", bytes);
        }
        for (String name : SETS) {
            for (int layer = 1; layer <= 2; layer++) {
                for (String suffix : name.equals("mummy") ? List.of("") : List.of("", "_overlay")) {
                    String base = "textures/models/armor/" + name + "_armor_";
                    String path = layer + suffix + ".png";
                    var data = source.get("assets/atum/" + base + path);
                    if (data == null) throw new IllegalStateException("Missing local armor texture " + base + path);
                    output.put(base + "layer_" + path, data);
                }
            }
        }
    }
}
