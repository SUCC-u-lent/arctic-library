//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.entity.SittableEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.*;

public class SitNearBaby<E extends PathAwareEntity & SittableEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(1)
                .hasMemory(MemoryModuleType.MOBS);
    }

    LivingEntity target;

    @Override
    protected boolean shouldRun(ServerWorld level, E entity) {
        if (this.target == null || this.target.isRemoved() || this.target.isDead()) this.target = level.getEntitiesByClass(AnimalEntity.class, entity.getBoundingBox().expand(2), PassiveEntity::isBaby)
                .stream()
                .min(Comparator.comparing(entity::distanceTo))
                .orElse(null);
        return this.target != null && !this.target.isRemoved() && this.target.isAlive() && entity.canSee(this.target);
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        entity.setSitting(entity.getBoundingBox().expand(2).intersects(this.target.getBoundingBox()));
    }
}
