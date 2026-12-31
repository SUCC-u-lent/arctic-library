//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class FlyToWalkTarget<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(3).hasMemory(MemoryModuleType.WALK_TARGET).noMemory(MemoryModuleType.PATH).usesMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);

    @Nullable
    protected Path path;
    @Nullable
    protected BlockPos lastTargetPos;
    protected float speedModifier;
    protected WalkTarget walkTarget;

    public FlyToWalkTarget() {
        runFor(entity -> entity.getRandom().nextInt(100) + 150);
        cooldownFor(entity -> entity.getRandom().nextInt(40));
    }

    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
        Brain<?> brain = entity.getBrain();
        walkTarget = BrainUtils.getMemory(brain, MemoryModuleType.WALK_TARGET);

        if (walkTarget != null && !hasReachedTarget(entity, walkTarget) && attemptNewPath(entity, walkTarget, false)) {
            this.lastTargetPos = walkTarget.getLookTarget().getBlockPos();

            return true;
        }

        BrainUtils.clearMemory(brain, MemoryModuleType.WALK_TARGET);
        BrainUtils.clearMemory(brain, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);

        return false;
    }

    @Override
    protected boolean shouldKeepRunning(E entity) {
        if (this.path == null || this.lastTargetPos == null)
            return false;

        if (entity.getNavigation().isIdle())
            return false;

        WalkTarget walkTarget = BrainUtils.getMemory(entity, MemoryModuleType.WALK_TARGET);

        return walkTarget != null && !hasReachedTarget(entity, walkTarget);
    }

    @Override
    protected void start(E entity) {
        startOnNewPath(entity);
    }

    @Override
    protected void tick(E entity) {
        Path path = entity.getNavigation().getCurrentPath();
        Brain<?> brain = entity.getBrain();

        if (this.path != path) {
            this.path = path;

            BrainUtils.setMemory(brain, MemoryModuleType.PATH, path);
        }

        if (path != null && this.lastTargetPos != null) {
            walkTarget = BrainUtils.getMemory(brain, MemoryModuleType.WALK_TARGET);

            if (walkTarget != null && walkTarget.getLookTarget().getBlockPos().getSquaredDistance(this.lastTargetPos) > 4 && attemptNewPath(entity, walkTarget, hasReachedTarget(entity, walkTarget))) {
                this.lastTargetPos = walkTarget.getLookTarget().getBlockPos();

                startOnNewPath(entity);
            }
        }
    }

    @Override
    protected void stop(E entity) {
        Brain<?> brain = entity.getBrain();
        walkTarget = BrainUtils.getMemory(brain, MemoryModuleType.WALK_TARGET);

        if (!entity.getNavigation().isNearPathStartPos() || !BrainUtils.hasMemory(brain, MemoryModuleType.WALK_TARGET) || (walkTarget != null && hasReachedTarget(entity, walkTarget)))
            this.cooldownFinishedAt = 0;

        entity.getNavigation().stop();
        BrainUtils.clearMemories(brain, MemoryModuleType.WALK_TARGET, MemoryModuleType.PATH);

        this.path = null;
    }

    protected boolean attemptNewPath(E entity, WalkTarget walkTarget, boolean reachedCurrentTarget) {
        Brain<?> brain = entity.getBrain();
        BlockPos pos = walkTarget.getLookTarget().getBlockPos();
        this.path = entity.getNavigation().findPathTo(pos, 0);
        this.speedModifier = walkTarget.getSpeed();

        if (reachedCurrentTarget) {
            BrainUtils.clearMemory(brain, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);

            return false;
        }

        if (this.path != null && this.path.reachesTarget()) {
            BrainUtils.clearMemory(brain, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        }
        else {
            BrainUtils.setMemory(brain, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE, entity.getWorld().getTime());
        }

        if (this.path != null)
            return true;

        Vec3d newTargetPos = findTo(entity, Vec3d.ofBottomCenter(pos));
        // Below code was old, this is how it found path on the land, which it did by looking for a valid path with 0.0 weight
        // This simply doesn't work for flight purposes where we cant guarantee every node will be 0.
        // e.g Ender Wyrm might have a valid position above a chorus fruit tree, but because its too low to the ground and/or below Y=80 the node has a high pathfinding penalty, thus the program will think theres no valid path.
//        Vec3d newTargetPos = NoPenaltyTargeting.findTo(entity, 10, 7, Vec3d.ofBottomCenter(pos), MathHelper.HALF_PI);
        if (newTargetPos != null) {
            this.path = entity.getNavigation().findPathTo(newTargetPos.getX(), newTargetPos.getY(), newTargetPos.getZ(), 0);

            return this.path != null;
        }

        return false;
    }

    protected boolean hasReachedTarget(E entity, WalkTarget target) {
        return target.getLookTarget().getBlockPos().getManhattanDistance(entity.getBlockPos()) <= target.getCompletionRange();
    }

    protected void startOnNewPath(E entity) {
        BrainUtils.setMemory(entity, MemoryModuleType.PATH, this.path);
        entity.getNavigation().startMovingAlong(this.path, this.speedModifier);
    }

    // Need to add custom methods for flight because we cant guarantee the nodes will have no path weight.
    // Yes typically flying navigation will have 0.0 as its weight but for example the Ender Wyrm has weight based on varius factors like the distance to blocks and deviance from its target height.
    @Nullable
    private static Vec3d findTo(PathAwareEntity entity, Vec3d end) {
        Vec3d vec3d = end.subtract(entity.getX(), entity.getY(), entity.getZ());
        boolean bl = NavigationConditions.isPositionTargetInRange(entity, 10);
        return findValid(entity, vec3d, bl);
    }
    private static Vec3d findValid(PathAwareEntity entity, Vec3d direction, boolean posTargetInRange) {
        return FuzzyPositions.guessBestPathTarget(entity, () -> {
            BlockPos blockPos = FuzzyPositions.localFuzz(entity.getRandom(), 10, 7, 0, direction.x, direction.z, (double)((float)Math.PI / 2F));
            if (blockPos == null) {
                return null;
            } else {
                BlockPos blockPos2 = FuzzyTargeting.towardTarget(entity, 10, posTargetInRange, blockPos);
                return blockPos2 == null ? null : validate(entity, blockPos2);
            }
        });
    }
    @Nullable
    public static BlockPos validate(PathAwareEntity entity, BlockPos pos) {
        pos = FuzzyPositions.upWhile(pos, entity.getWorld().getTopY(), (currentPos) -> NavigationConditions.isSolidAt(entity, currentPos));
        // Removed check for pathfinding penalty to be exactly 0.
        // water check requires us to not have the swimming flag.
        boolean canSwim = entity.getNavigation().canSwim();
        return canSwim || !NavigationConditions.isWaterAt(entity, pos) ? pos : null;
    }
}