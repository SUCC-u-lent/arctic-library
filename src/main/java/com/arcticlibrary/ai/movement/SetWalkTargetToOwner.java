//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.*;

public class SetWalkTargetToOwner<E extends PathAwareEntity & Tameable> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return List.of(
                Pair.of(MemoryModuleType.WALK_TARGET, MemoryModuleState.VALUE_ABSENT)
        );
    }
    public boolean createDefaultPredicate(E entity, LivingEntity target) {
        double followDistance = entity.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE);
        return target != null && target.isAlive() && target.isPartOfGame() && !target.isRemoved() && entity.squaredDistanceTo(target) > followDistance * followDistance;
    }

    Function<E, Integer> completionDistance = (e)->1;
    Function<E, Float> speed = (e)->1f;
    BiPredicate<E, @Nullable LivingEntity> seekOwnerPredicate = this::createDefaultPredicate;
    public SetWalkTargetToOwner<E> setCompletionDistance(Function<E, Integer> completionDistance) {
        this.completionDistance = completionDistance;
        return this;
    }
    public SetWalkTargetToOwner<E> setSpeed(Function<E, Float> speed) {
        this.speed = speed;
        return this;
    }
    public SetWalkTargetToOwner<E> setSeekOwnerPredicate(BiPredicate<E, @Nullable LivingEntity> seekOwnerPredicate) {
        this.seekOwnerPredicate = seekOwnerPredicate;
        return this;
    }

    LivingEntity owner;
    @Override
    protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
        this.owner = entity.getOwner();
        return super.doStartCheck(level, entity, gameTime) && this.seekOwnerPredicate.test(entity,this.owner);
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(this.owner, this.speed.apply(entity), this.completionDistance.apply(entity)));
    }
}
