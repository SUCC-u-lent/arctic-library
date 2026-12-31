//Human Made, AI Edited (0 created, 0 deleted, 5 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.ArcticLibrary;
import com.arcticlibrary.utils.Vec3dUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;
import java.util.function.*;

public class SetFlyTargetToMaintainDistance<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(3)
                .usesMemory(MemoryModuleType.LOOK_TARGET)
                .hasMemory(MemoryModuleType.ATTACK_TARGET)
                .noMemory(MemoryModuleType.WALK_TARGET);
    }

    BiFunction<E, LivingEntity, Float> idealDistance = (e,t)->20f;
    BiFunction<E, LivingEntity, Float> tooCloseDistance = (e,t)->10f;
    protected BiFunction<E, LivingEntity, Float> speedMod = (owner, target) -> 1f;
    protected ToIntBiFunction<E, LivingEntity> closeEnoughWhen = (owner, target) -> 0;

    public SetFlyTargetToMaintainDistance<E> setIdealDistance(BiFunction<E, LivingEntity, Float> func) {
        this.idealDistance = func;
        return this;
    }
    public SetFlyTargetToMaintainDistance<E> setTooCloseDistance(BiFunction<E, LivingEntity, Float> func) {
        this.tooCloseDistance = func;
        return this;
    }
    public SetFlyTargetToMaintainDistance<E> speedMod(BiFunction<E, LivingEntity, Float> speedModifier) {
        this.speedMod = speedModifier;
        return this;
    }
    public SetFlyTargetToMaintainDistance<E> closeEnoughDist(ToIntBiFunction<E, LivingEntity> closeEnoughMod) {
        this.closeEnoughWhen = closeEnoughMod;
        return this;
    }
    LivingEntity target;
    Vec3d targetPos;

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        this.target = null;
        this.targetPos = null;
    }

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        target = BrainUtils.getTargetOfEntity(entity);
        if (target == null || target.isRemoved() || target.isDead() || target.getHealth() <= 0) return false;
        Vec3d equalisedDir = Vec3dUtils.direction(target.getPos(), entity.getPos());
        float idealDistance = this.idealDistance.apply(entity,target);
        this.targetPos = this.target.getPos()
                .add(equalisedDir.multiply(idealDistance / 2))
                .add(0,idealDistance / 2, 0);
        float distanceToTarget = entity.distanceTo(target);
        float tooCloseDistance = this.tooCloseDistance.apply(entity,target);
        float idealDistanceDistance = this.idealDistance.apply(entity,target);

        boolean tooClose = distanceToTarget <= tooCloseDistance;
        boolean isInIdealDistance = !tooClose && distanceToTarget <= idealDistanceDistance;
        return this.target != null && this.targetPos != null && !isInIdealDistance;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        Brain<?> brain = entity.getBrain();
        LivingEntity target = BrainUtils.getTargetOfEntity(entity);

        float distanceToTarget = entity.distanceTo(target);
        float tooCloseDistance = this.tooCloseDistance.apply(entity,target);
        float idealDistanceDistance = this.idealDistance.apply(entity,target);

        boolean tooClose = distanceToTarget <= tooCloseDistance;
        boolean isInIdealDistance = !tooClose && distanceToTarget <= idealDistanceDistance;
        if (entity.getVisibilityCache().canSee(target) && isInIdealDistance) {
            BrainUtils.clearMemory(brain, MemoryModuleType.WALK_TARGET);
        }
        else {
            if (tooClose)
                ArcticLibrary.LOGGER.warn("Too close to target! Fleeing. distance={}",distanceToTarget);
            else
                ArcticLibrary.LOGGER.info("Chasing target... distance={}, goal={}",distanceToTarget,tooCloseDistance);
            BrainUtils.setMemory(brain, MemoryModuleType.LOOK_TARGET, new EntityLookTarget(target, true));
            BrainUtils.setMemory(brain, MemoryModuleType.WALK_TARGET, new WalkTarget(this.targetPos, this.speedMod.apply(entity, target), this.closeEnoughWhen.applyAsInt(entity, target)));
        }
    }
}
