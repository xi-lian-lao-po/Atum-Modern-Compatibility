package com.hp.sandbound;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BasinPortal extends Block {
    static final ResourceKey<Level> ATUM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("atum", "atum"));
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    BasinPortal(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos cause, boolean moving) {
        if (!level.isClientSide()) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Basin.find(level, pos, this) == null) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel source) || entity.isPassenger() || entity.isVehicle()
                || !entity.isAlive() || entity.getY() >= pos.getY() + 0.875) return;
        if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown();
            return;
        }
        travel(source, entity, pos);
    }

    private Entity travel(ServerLevel source, Entity entity, BlockPos pos) {
        if (source.dimension() != ATUM && source.dimension() != Level.OVERWORLD) return null;
        ServerLevel target = source.getServer().getLevel(source.dimension() == ATUM ? Level.OVERWORLD : ATUM);
        if (target == null || !entity.canChangeDimensions()) return null;
        Basin entrance = Basin.find(source, pos, this);
        if (entrance == null) {
            source.scheduleTick(pos, this, 1);
            return null;
        }
        Basin exit = PortalLinks.destination(target, entrance.center());
        if (exit == null) return null;
        Vec3 landing = Vec3.atBottomCenterOf(exit.center());
        var bounds = entity.getBoundingBox().move(landing.subtract(entity.position()));
        if (!target.noCollision(entity, bounds)) return null;
        var moved = entity.changeDimension(target, new net.minecraftforge.common.util.ITeleporter() {
            @Override
            public net.minecraft.world.level.portal.PortalInfo getPortalInfo(Entity traveler, ServerLevel destination,
                    java.util.function.Function<ServerLevel, net.minecraft.world.level.portal.PortalInfo> fallback) {
                return new net.minecraft.world.level.portal.PortalInfo(landing, Vec3.ZERO, traveler.getYRot(), traveler.getXRot());
            }
            @Override
            public Entity placeEntity(Entity traveler, ServerLevel from, ServerLevel to, float yaw,
                                      java.util.function.Function<Boolean,Entity> reposition) {
                return reposition.apply(false);
            }
        });
        if (moved != null) {
            moved.setPortalCooldown();
            target.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL,
                    new net.minecraft.world.level.ChunkPos(exit.center()), 3, exit.center());
        }
        return moved;
    }
}
