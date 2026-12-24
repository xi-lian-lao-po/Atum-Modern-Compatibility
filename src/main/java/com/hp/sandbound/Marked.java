package com.hp.sandbound;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.*;

final class Marked extends MobEffect {
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, "atum");
    static final RegistryObject<Marked> MARK = EFFECTS.register("marked_for_death", Marked::new);
    private Marked() { super(MobEffectCategory.NEUTRAL, 0x562127); }

    @Override public java.util.List<net.minecraft.world.item.ItemStack> getCurativeItems() { return java.util.List.of(); }

    @Override public void addAttributeModifiers(LivingEntity victim, net.minecraft.world.entity.ai.attributes.AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(victim,attributes,amplifier);
        if (!victim.level().isClientSide) victim.getPersistentData().remove("AtumAssassinDelay");
    }

    @Override public boolean isDurationEffectTick(int duration, int amplifier) { return duration % 10 == 0; }
    @Override public void applyEffectTick(LivingEntity victim, int amplifier) {
        if (!(victim instanceof ServerPlayer player) || !(victim.level() instanceof ServerLevel level)
                || level.dimension() != BasinPortal.ATUM || player.isCreative() || player.isSpectator()
                || !DesertConfig.ASSASSIN.enabled().get() || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        int base=DesertConfig.PURSUIT.get();
        if (base==0) return;
        var data=player.getPersistentData();
        double scale=Math.max(1,(amplifier+Math.ceil(level.getCurrentDifficultyAt(player.blockPosition()).getEffectiveDifficulty()))/1.33);
        int delay=data.contains("AtumAssassinDelay")?data.getInt("AtumAssassinDelay"):(int)(base/scale);
        data.putInt("AtumAssassinDelay",Math.max(0,delay-10));
        if (delay>10) return;
        var random = player.getRandom();
        if (!level.getEntitiesOfClass(SandBandit.class, player.getBoundingBox().inflate(64),
                bandit -> bandit.getType()==DesertMobs.ASSASSIN.get() && bandit.getTarget()==player).isEmpty()) return;
        for (int n=0; n<8; n++) {
            var pos = player.blockPosition().offset((24+random.nextInt(24))*(random.nextBoolean()?1:-1),0,(24+random.nextInt(24))*(random.nextBoolean()?1:-1));
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.hasChunksAt(pos.getX()-10,pos.getZ()-10,pos.getX()+10,pos.getZ()+10)) continue;
            pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,pos);
            if (Math.abs(pos.getY()-player.getY()) > 12 || !net.minecraft.world.entity.monster.Monster.checkAnyLightMonsterSpawnRules(
                    DesertMobs.ASSASSIN.get(),level,MobSpawnType.EVENT,pos,random)) continue;
            var assassin=DesertMobs.ASSASSIN.get().create(level);
            if (assassin == null) break;
            assassin.moveTo(pos,0,0);
            if (!level.noCollision(assassin)) continue;
            assassin.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.EVENT,null, null);
            assassin.mark(player);
            if (level.addFreshEntity(assassin)) {
                data.remove("AtumAssassinDelay");
                break;
            }
        }
        return;
    }
}
