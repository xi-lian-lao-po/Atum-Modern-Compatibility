package com.hp.sandbound;

import net.minecraft.core.*;
import net.minecraft.sounds.*;
import net.minecraft.stats.Stats;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

final class QuailEggEntity extends ThrowableItemProjectile {
    QuailEggEntity(EntityType<? extends QuailEggEntity> type, Level level) { super(type,level); }
    @Override protected Item getDefaultItem() { return DesertFauna.item("quail_egg"); }
    @Override protected void onHitEntity(EntityHitResult hit) {
        hit.getEntity().hurt(damageSources().thrown(this,getOwner()),0);
    }
    @Override protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) return;
        if (random.nextInt(8)==0) {
            int count=random.nextInt(32)==0 ? 4 : 1;
            for(int i=0;i<count;i++) {
                var bird=DesertFauna.QUAIL.get().create(level());
                if(bird==null) break;
                bird.setAge(-24000);
                bird.moveTo(getX(),getY(),getZ(),getYRot(),0);
                if (level().noCollision(bird)) level().addFreshEntity(bird);
            }
        }
        level().broadcastEntityEvent(this,(byte)3);
        discard();
    }

    static final class Egg extends EggItem {
        Egg() { super(new Item.Properties().stacksTo(16)); }
        public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
            var egg=new QuailEggEntity(DesertFauna.QUAIL_EGG.get(),level);
            egg.setPos(pos.x(),pos.y(),pos.z());
            egg.setItem(stack);
            return egg;
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack held=player.getItemInHand(hand);
            if (!level.isClientSide) {
                Projectile egg=asProjectile(level,player.getEyePosition(),held,player.getDirection());
                egg.setOwner(player);
                egg.shootFromRotation(player,player.getXRot(),player.getYRot(),0,1.5F,1);
                if (!level.addFreshEntity(egg)) return InteractionResultHolder.fail(held);
                level.playSound(null,player.blockPosition(),SoundEvents.EGG_THROW,SoundSource.PLAYERS,0.5F,1);
                if (!player.getAbilities().instabuild) held.shrink(1);
                player.awardStat(Stats.ITEM_USED.get(this));
            }
            return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
        }
    }
}
