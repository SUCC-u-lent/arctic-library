//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai;

import net.minecraft.entity.ai.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.ToDoubleFunction;

public class FuzzyTargetingExtension {

    @Nullable
    public static Vec3d find(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, int verticalRange) {
        Objects.requireNonNull(entity);
        return find(entity, rootPos, horizontalRange, verticalRange, entity::getPathfindingFavor);
    }

    @Nullable
    public static Vec3d find(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, int verticalRange, ToDoubleFunction<BlockPos> scorer) {
        boolean bl = NavigationConditions.isPositionTargetInRange(entity, horizontalRange);
        return FuzzyPositions.guessBest(() -> {
            BlockPos blockPos = FuzzyPositions.localFuzz(entity.getRandom(), horizontalRange, verticalRange);
            BlockPos blockPos2 = towardTarget(entity, rootPos, horizontalRange, bl, blockPos);
            return blockPos2 == null ? null : FuzzyTargeting.validate(entity, blockPos2);
        }, scorer);
    }

    @Nullable
    public static Vec3d findTo(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, int verticalRange, Vec3d end) {
        Vec3d vec3d = end.subtract(rootPos.getX(), rootPos.getY(), rootPos.getZ());
        boolean bl = NavigationConditions.isPositionTargetInRange(entity, horizontalRange);
        return findValid(entity, rootPos, horizontalRange, verticalRange, vec3d, bl);
    }

    @Nullable
    public static Vec3d findFrom(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, int verticalRange, Vec3d start) {
        Vec3d vec3d = rootPos.subtract(start);
        boolean bl = NavigationConditions.isPositionTargetInRange(entity, horizontalRange);
        return findValid(entity, rootPos, horizontalRange, verticalRange, vec3d, bl);
    }

    @Nullable
    private static Vec3d findValid(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, int verticalRange, Vec3d direction, boolean posTargetInRange) {
        return FuzzyPositions.guessBestPathTarget(entity, () -> {
            BlockPos blockPos = FuzzyPositions.localFuzz(entity.getRandom(), horizontalRange, verticalRange, 0, direction.x, direction.z, (double)((float)Math.PI / 2F));
            if (blockPos == null) {
                return null;
            } else {
                BlockPos blockPos2 = towardTarget(entity, rootPos, horizontalRange, posTargetInRange, blockPos);
                return blockPos2 == null ? null : FuzzyTargeting.validate(entity, blockPos2);
            }
        });
    }
    @Nullable
    public static BlockPos towardTarget(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, boolean posTargetInRange, BlockPos relativeInRangePos) {
        BlockPos blockPos = towardTarget(entity, rootPos, horizontalRange, entity.getRandom(), relativeInRangePos);
        return !NavigationConditions.isHeightInvalid(blockPos, entity) && !NavigationConditions.isPositionTargetOutOfWalkRange(posTargetInRange, entity, blockPos) && !NavigationConditions.isInvalidPosition(entity.getNavigation(), blockPos) ? blockPos : null;
    }

    public static BlockPos towardTarget(PathAwareEntity entity, Vec3d rootPos, int horizontalRange, Random random, BlockPos fuzz) {
        int i = fuzz.getX();
        int j = fuzz.getZ();
        if (entity.hasPositionTarget() && horizontalRange > 1) {
            BlockPos blockPos = entity.getPositionTarget();
            if (rootPos.getX() > (double)blockPos.getX()) {
                i -= random.nextInt(horizontalRange / 2);
            } else {
                i += random.nextInt(horizontalRange / 2);
            }

            if (rootPos.getZ() > (double)blockPos.getZ()) {
                j -= random.nextInt(horizontalRange / 2);
            } else {
                j += random.nextInt(horizontalRange / 2);
            }
        }

        return BlockPos.ofFloored((double)i + rootPos.getX(), (double)fuzz.getY() + rootPos.getY(), (double)j + rootPos.getZ());
    }
}
