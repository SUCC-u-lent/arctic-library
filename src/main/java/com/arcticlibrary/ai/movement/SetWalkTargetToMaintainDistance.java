//Human Made, AI Edited (0 created, 1 deleted, 2 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.utils.Vec3dUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.ai.brain.task.LookTargetUtil;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.custom.path.*;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.*;

public class SetWalkTargetToMaintainDistance<E extends PathAwareEntity> extends SetWalkTargetToAttackTarget<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(3)
                .usesMemories(MemoryModuleType.LOOK_TARGET, MemoryModuleType.WALK_TARGET)
                .hasMemory(MemoryModuleType.ATTACK_TARGET);
    }

    BiFunction<E, LivingEntity, Float> idealDistance = (e,t)-> (float) (e.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE));
    BiFunction<E, LivingEntity, Float> tooCloseDistance = (e,t)-> (float) (e.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE) / 2f);

    public SetWalkTargetToMaintainDistance<E> setIdealDistance(BiFunction<E, LivingEntity, Float> func) {
        this.idealDistance = func;
        return this;
    }
    public SetWalkTargetToMaintainDistance<E> setTooCloseDistance(BiFunction<E, LivingEntity, Float> func) {
        this.tooCloseDistance = func;
        return this;
    }

    boolean isTooFar(E entity) {
        LivingEntity target = BrainUtils.getTargetOfEntity(entity);
        return target != null && entity.distanceTo(target) > this.idealDistance.apply(entity,target);
    }
    boolean isTooClose(E entity) {
        LivingEntity target = BrainUtils.getTargetOfEntity(entity);
        return target != null && entity.distanceTo(target) < this.tooCloseDistance.apply(entity,target);
    }

    @Override
    protected void start(E entity) {
        if (isTooFar(entity)) {
            super.start(entity);
        }
        else if (isTooClose(entity)) {
            startFleeBehavior(entity);
        }
        else {
            BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
        }
    }

    private Optional<BlockPos> findClosestWater(BlockView world, Entity entity) {
        BlockPos blockPos = entity.getBlockPos();
        if (!world.getBlockState(blockPos).getCollisionShape(world, blockPos).isEmpty()) {
            return Optional.empty();
        } else {
            Predicate<BlockPos> predicate;
            if (MathHelper.ceil(entity.getWidth()) == 2) {
                //noinspection deprecation
                predicate = (pos) -> BlockPos.streamSouthEastSquare(pos).allMatch((posx) -> world.getFluidState(posx).isIn(FluidTags.WATER));
            } else {
                predicate = (pos) -> world.getFluidState(pos).isIn(FluidTags.WATER);
            }

            return BlockPos.findClosest(blockPos, 5, 1, predicate);
        }
    }
    @Nullable
    private Vec3d findTarget(E entity, ServerWorld world) {
        if (entity.isOnFire()) {
            Optional<Vec3d> optional = this.findClosestWater(world, entity).map(Vec3d::ofBottomCenter);
            if (optional.isPresent()) {
                return (Vec3d)optional.get();
            }
        }

        return FuzzyTargeting.find(entity, 5, 4);
    }
    private void startFleeBehavior(E entity) {
        LivingEntity target = BrainUtils.getTargetOfEntity(entity);
        Objects.requireNonNull(target);
        Vec3d targetPos = findTarget(entity, (ServerWorld) entity.getWorld());
        if (!BrainUtils.hasMemory(entity, MemoryModuleType.WALK_TARGET)) {
            if (targetPos != null) {
                entity.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(targetPos, this.speedMod.apply(entity, target), 0));
            } else {
                Vec3d dirTarget = Vec3dUtils.direction(entity.getPos(), target.getPos())
                        .multiply(-this.idealDistance.apply(entity, target));
                BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(entity.getPos().add(dirTarget), this.speedMod.apply(entity, target), 0));
            }
        }
        BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new EntityLookTarget(target, true));
    }
}
