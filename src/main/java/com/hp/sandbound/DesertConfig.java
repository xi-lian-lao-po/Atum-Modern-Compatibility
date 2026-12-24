package com.hp.sandbound;

import net.minecraftforge.common.ForgeConfigSpec;

final class DesertConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue DRY_SOIL = BUILDER.define("environment.dryPlacedDirt",true);
    static final ForgeConfigSpec.BooleanValue ALLOW_CREATION = BUILDER.define("portal.allowCreation",true);
    static final ForgeConfigSpec.BooleanValue START = BUILDER.define("start.startInAtum",false);
    static final ForgeConfigSpec.BooleanValue START_PORTAL = BUILDER.define("start.createPortal",false);
    static final ForgeConfigSpec.ConfigValue<String> START_STRUCTURE = BUILDER.define("start.shelter","atum:tent_small");
    static final ForgeConfigSpec.BooleanValue EXPLOSION_BLOCKS = BUILDER.define("artifacts.explosiveArrowBreaksBlocks", true);
    static final ForgeConfigSpec.BooleanValue FIRE_BLOCKS = BUILDER.define("artifacts.fireArrowIgnitesBlocks", true);
    static final ForgeConfigSpec.BooleanValue LIGHTNING = BUILDER.define("artifacts.tefnutRealLightning", true);
    record MobStats(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.DoubleValue health,
                    ForgeConfigSpec.DoubleValue damage, ForgeConfigSpec.DoubleValue armor, ForgeConfigSpec.DoubleValue speed) {
        static MobStats define(String path, double health, double damage, double armor, double speed) {
            String id = "mobs." + path + ".";
            return new MobStats(BUILDER.define(id + "enabled", true),
                    BUILDER.defineInRange(id + "health", health, 1, 1024),
                    BUILDER.defineInRange(id + "damage", damage, 0, 2048),
                    BUILDER.defineInRange(id + "armor", armor, 0, 30),
                    BUILDER.defineInRange(id + "speed", speed, 0, 2));
        }

        void apply(net.minecraft.world.entity.Mob mob) {
            var tag = mob.getPersistentData();
            if (tag.getBoolean("AtumStatsApplied")) return;
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(health.get());
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(damage.get());
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(armor.get());
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(speed.get());
            mob.setHealth(mob.getMaxHealth());
            tag.putBoolean("AtumStatsApplied", true);
        }
    }
    static final ForgeConfigSpec.BooleanValue ANNOUNCE_PHARAOH = BUILDER.define("mobs.displayPharaohSlainMessage", true);
    static final ForgeConfigSpec.IntValue PURSUIT = BUILDER.defineInRange("mobs.markedForDeathFrequency",1000,0,10000);
    static final ForgeConfigSpec.IntValue PATROL = BUILDER.defineInRange("mobs.banditPatrolFrequency", 1000, 0, 10000);
    static final MobStats GOLDEN = MobStats.define("golden_scarab",24,3,0,0.25);
    static final MobStats ALPHA = MobStats.define("alpha_wolf",24,8,0,0.3);
    static final ForgeConfigSpec.DoubleValue TAMED_ALPHA = BUILDER.defineInRange("mobs.alpha_wolf.tamedHealth",36.0,1,1024);
    static final MobStats ASSASSIN = MobStats.define("assassin", 40, 5, 4, 0.29);
    static final MobStats SERGEANT = MobStats.define("sergeant", 36, 5, 8, 0.25);
    static final MobStats WARLORD = MobStats.define("bandit_warlord", 250, 4, 10, 0.3);
    static final MobStats PHARAOH = MobStats.define("pharaoh", 300, 8, 10, 0.3);
    static final MobStats GUARD = MobStats.define("stoneguard", 40, 3, 10, 0.25);
    static final MobStats WARDEN = MobStats.define("stonewarden", 120, 6, 15, 0.23);
    static final MobStats ALLY_GUARD = MobStats.define("stoneguard_friendly", 70, 3, 10, 0.25);
    static final MobStats ALLY_WARDEN = MobStats.define("stonewarden_friendly", 180, 6, 15, 0.23);
    static final ForgeConfigSpec.BooleanValue SANDSTORMS = BUILDER.define("sandstorm.enabled", true);
    static final ForgeConfigSpec.IntValue SAND_LAYER_CHANCE = BUILDER.defineInRange("sandstorm.sandLayerRarity",60,0,10000);
    static final ForgeConfigSpec.IntValue STORM_TRANSITION = BUILDER.defineInRange("sandstorm.transitionSeconds",25,0,100);
    static final ForgeConfigSpec.IntValue STORM_FOG = BUILDER.defineInRange("sandstorm.fog",2,0,100);
    static final ForgeConfigSpec.IntValue STORM_LIGHT = BUILDER.defineInRange("sandstorm.brightness",75,0,100);
    static final ForgeConfigSpec.IntValue STORM_ALPHA = BUILDER.defineInRange("sandstorm.opacity",10,0,100);
    static final ForgeConfigSpec.IntValue HELMET_ALPHA = BUILDER.defineInRange("sandstorm.helmetOpacity",40,0,100);
    static final ForgeConfigSpec SPEC = BUILDER.build();
}
