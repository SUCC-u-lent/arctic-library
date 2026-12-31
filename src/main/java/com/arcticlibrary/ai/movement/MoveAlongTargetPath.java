//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.ai.ArcticMemories;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.*;

public class MoveAlongTargetPath<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(2)
                .hasMemory(ArcticMemories.MOVE_PATH.get())
                .usesMemory(MemoryModuleType.WALK_TARGET);
    }

    List<WalkTarget> walkTargetPath = new ArrayList<>();
    WalkTarget currentTarget;
    @Override protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
        this.walkTargetPath = BrainUtils.memoryOrDefault(entity, ArcticMemories.MOVE_PATH.get(), ArrayList::new);
        if (this.walkTargetPath.isEmpty()) return false;
        this.currentTarget = this.walkTargetPath.removeLast();
        return super.doStartCheck(level, entity, gameTime) && this.currentTarget != null;
    }
    @Override protected boolean shouldKeepRunning(E entity) {
        if (this.walkTargetPath == null && this.currentTarget == null)
            return false;
        return this.currentTarget != null && this.walkTargetPath != null && (!this.walkTargetPath.isEmpty() || !hasReachedTarget(entity, this.currentTarget));
    }

    @Override protected void start(E entity) {
        super.start(entity);
        this.moveToWalkTarget(entity, this.currentTarget);
    }

    @Override protected void tick(E entity) {
        super.tick(entity);
        if (this.walkTargetPath.isEmpty()) return;
        if (this.currentTarget == null || hasReachedTarget(entity, this.currentTarget)) {
            this.currentTarget = this.walkTargetPath.removeLast();
            this.moveToWalkTarget(entity, this.currentTarget);
        }
        if (!entity.getMoveControl().isMoving()) this.moveToWalkTarget(entity, this.currentTarget);
    }

    protected void moveToWalkTarget(E entity, WalkTarget walkTarget) {
        Vec3d targetPosition = walkTarget.getLookTarget().getPos();
        BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
        entity.getNavigation().stop();
        entity.getMoveControl().moveTo(targetPosition.x, targetPosition.y, targetPosition.z, walkTarget.getSpeed());
    }
    protected boolean hasReachedTarget(E entity, WalkTarget target) {
        return target.getLookTarget().getBlockPos().getManhattanDistance(entity.getBlockPos()) <= target.getCompletionRange();
    }
}
