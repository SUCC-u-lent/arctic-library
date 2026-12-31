//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.entity;

import com.mojang.datafixers.util.Either;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Unit;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.List;

public interface SleepableEntity {
    default Either<PlayerEntity.SleepFailureReason, Unit> trySleep(BlockPos pos) {
        return this.trySleep(((LivingEntity) this), pos);
    }
    default boolean isSleepingHours() {
        World world = ((Entity)this).getWorld();
        long time = world.getTimeOfDay() % 24000L;
        return time >= 12000L;
    }
    // region Try Sleep
    private Either<PlayerEntity.SleepFailureReason, Unit> super_trySleep(LivingEntity entity, BlockPos pos) {
        entity.sleep(pos);
        return Either.right(Unit.INSTANCE);
    }
    private Either<PlayerEntity.SleepFailureReason, Unit> trySleep(LivingEntity entity,BlockPos pos) {
        Direction direction = (Direction)entity.getWorld().getBlockState(pos).get(HorizontalFacingBlock.FACING);
        if (!entity.isSleeping() && entity.isAlive()) {
            if (!entity.getWorld().getDimension().natural()) {
                return Either.left(PlayerEntity.SleepFailureReason.NOT_POSSIBLE_HERE);
            } else if (!this.isBedWithinRange(entity, pos, direction)) {
                return Either.left(PlayerEntity.SleepFailureReason.TOO_FAR_AWAY);
            } else if (this.isBedObstructed(entity, pos, direction)) {
                return Either.left(PlayerEntity.SleepFailureReason.OBSTRUCTED);
            } else {
                if (entity.getWorld().isDay()) {
                    return Either.left(PlayerEntity.SleepFailureReason.NOT_POSSIBLE_NOW);
                } else {
                    double d = 8.0;
                    double e = 5.0;
                    Vec3d vec3d = Vec3d.ofBottomCenter(pos);
                    List<HostileEntity> list = entity.getWorld().getEntitiesByClass(HostileEntity.class, new Box(vec3d.getX() - (double)d, vec3d.getY() - (double)e, vec3d.getZ() - (double)d, vec3d.getX() + (double)d, vec3d.getY() + (double)e, vec3d.getZ() + (double)d), (e2) -> e2.canTarget(entity));
                    if (!list.isEmpty()) {
                        return Either.left(PlayerEntity.SleepFailureReason.NOT_SAFE);
                    }

                    Either<PlayerEntity.SleepFailureReason, Unit> either = super_trySleep(entity, pos);
                    if (!((ServerWorld)entity.getWorld()).isSleepingEnabled()) {
                        entity.sendMessage(Text.translatable("sleep.not_possible"));
                    }
                    return either;
                }
            }
        } else {
            return Either.left(PlayerEntity.SleepFailureReason.OTHER_PROBLEM);
        }
    }
    private boolean isBedWithinRange(LivingEntity entity,BlockPos pos, Direction direction) {
        return this.isBedWithinRange(entity,pos) || this.isBedWithinRange(entity,pos.offset(direction.getOpposite()));
    }
    private boolean isBedWithinRange(LivingEntity entity,BlockPos pos) {
        Vec3d vec3d = Vec3d.ofBottomCenter(pos);
        return Math.abs(entity.getX() - vec3d.getX()) <= (double)3.0F && Math.abs(entity.getY() - vec3d.getY()) <= (double)2.0F && Math.abs(entity.getZ() - vec3d.getZ()) <= (double)3.0F;
    }
    private boolean isBedObstructed(LivingEntity entity,BlockPos pos, Direction direction) {
        BlockPos blockPos = pos.up();
        return !this.doesNotSuffocate(entity, blockPos) || !this.doesNotSuffocate(entity, blockPos.offset(direction.getOpposite()));
    }
    private boolean doesNotSuffocate(LivingEntity entity, BlockPos pos) {
        return !entity.getWorld().getBlockState(pos).shouldSuffocate(entity.getWorld(), pos);
    }
    // endregion
}
