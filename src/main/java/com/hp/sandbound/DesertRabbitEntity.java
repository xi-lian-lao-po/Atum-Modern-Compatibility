package com.hp.sandbound;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.Level;

public class DesertRabbitEntity extends Rabbit {
    private static final TagKey<Item> CROPS_FLAX = TagKey.create(
            Registries.ITEM, new ResourceLocation("c", "crops/flax"));

    private static final ResourceLocation SAND_PLAINS = new ResourceLocation("atum", "sand_plains");
    private static final ResourceLocation SAND_DUNES = new ResourceLocation("atum", "sand_dunes");
    private static final ResourceLocation SAND_HILLS = new ResourceLocation("atum", "sand_hills");
    private static final ResourceLocation LIMESTONE_MOUNTAINS = new ResourceLocation("atum", "limestone_mountains");
    private static final ResourceLocation LIMESTONE_CRAGS = new ResourceLocation("atum", "limestone_crags");
    private static final ResourceLocation SPARSE_WOODS = new ResourceLocation("atum", "sparse_woods");
    private static final ResourceLocation DENSE_WOODS = new ResourceLocation("atum", "dense_woods");
    private static final ResourceLocation OASIS = new ResourceLocation("atum", "oasis");
    private static final ResourceLocation DEAD_OASIS = new ResourceLocation("atum", "dead_oasis");
    private static final ResourceLocation DRIED_RIVER = new ResourceLocation("atum", "dried_river");

    public DesertRabbitEntity(EntityType<? extends DesertRabbitEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0D, this.createFlaxIngredient(), false));
        this.goalSelector.addGoal(4, new AvoidEntityGoal<>(this, DesertWolfEntity.class, 16.0F, 2.2D, 2.6D));
    }

    private Ingredient createFlaxIngredient() {
        return Ingredient.of(CROPS_FLAX);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        Item flax = DesertFauna.item("flax");
        return stack.is(CROPS_FLAX) || stack.getItem() == flax || super.isFood(stack);
    }

    private Rabbit.Variant getVariantForBiome(Level level) {
        ResourceLocation biomeId = level.registryAccess().registryOrThrow(Registries.BIOME)
                .getKey(level.getBiome(this.blockPosition()).value());
        int roll = this.random.nextInt(100);
        if (SAND_PLAINS.equals(biomeId)) {
            return roll <= 80 ? Rabbit.Variant.BROWN : Rabbit.Variant.WHITE;
        }
        if (SAND_DUNES.equals(biomeId)) {
            return roll <= 60 ? Rabbit.Variant.WHITE : Rabbit.Variant.BLACK;
        }
        if (SAND_HILLS.equals(biomeId)) {
            return roll <= 30 ? Rabbit.Variant.WHITE : Rabbit.Variant.BLACK;
        }
        if (LIMESTONE_MOUNTAINS.equals(biomeId)) {
            return roll <= 30 ? Rabbit.Variant.BLACK : Rabbit.Variant.WHITE_SPLOTCHED;
        }
        if (LIMESTONE_CRAGS.equals(biomeId)) {
            return roll <= 30 ? Rabbit.Variant.WHITE_SPLOTCHED : Rabbit.Variant.GOLD;
        }
        if (SPARSE_WOODS.equals(biomeId) || DENSE_WOODS.equals(biomeId) || OASIS.equals(biomeId)) {
            return roll <= 50 ? Rabbit.Variant.BLACK : Rabbit.Variant.WHITE_SPLOTCHED;
        }
        if (DEAD_OASIS.equals(biomeId)) {
            return roll <= 33 ? Rabbit.Variant.BLACK
                    : roll <= 66 ? Rabbit.Variant.WHITE_SPLOTCHED : Rabbit.Variant.GOLD;
        }
        if (DRIED_RIVER.equals(biomeId)) {
            return roll <= 50 ? Rabbit.Variant.WHITE : Rabbit.Variant.BLACK;
        }
        return Rabbit.Variant.BROWN;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnData, net.minecraft.nbt.CompoundTag spawnTag) {
        Rabbit.Variant variant = this.getVariantForBiome(level.getLevel());
        if (spawnData instanceof Rabbit.RabbitGroupData groupData) {
            variant = groupData.variant;
        } else {
            spawnData = new Rabbit.RabbitGroupData(variant);
        }
        var group = super.finalizeSpawn(level, difficulty, spawnType, spawnData, spawnTag);
        this.setVariant(variant);
        return group;
    }

    @Override
    public DesertRabbitEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        DesertRabbitEntity child = new DesertRabbitEntity(DesertFauna.DESERT_RABBIT.get(), level);
        Rabbit.Variant variant = this.getVariantForBiome(level);
        if (this.random.nextInt(20) != 0) {
            if (partner instanceof DesertRabbitEntity other && this.random.nextBoolean()) {
                variant = other.getVariant();
            } else {
                variant = this.getVariant();
            }
        }
        child.setVariant(variant);
        return child;
    }
}
