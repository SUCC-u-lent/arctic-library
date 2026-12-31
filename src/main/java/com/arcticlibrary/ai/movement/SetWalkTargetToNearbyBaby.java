//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.*;

public class SetWalkTargetToNearbyBaby<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(3)
                .hasMemory(MemoryModuleType.MOBS)
                .noMemory(MemoryModuleType.WALK_TARGET)
                .usesMemory(MemoryModuleType.LOOK_TARGET);
    }

    LivingEntity target;

    @Override
    protected boolean shouldRun(ServerWorld level, E entity) {
        this.target = level.getEntitiesByClass(AnimalEntity.class, entity.getBoundingBox().expand(4), PassiveEntity::isBaby)
                .stream()
                .min(Comparator.comparing(entity::distanceTo))
                .orElse(null);
        return this.target != null && !this.target.isRemoved() && this.target.isAlive() && entity.canSee(this.target);
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        if (!entity.getBoundingBox().expand(2).intersects(this.target.getBoundingBox()))
            BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(this.target, 1, 1));
        BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new EntityLookTarget(this.target, true));
    }
}
