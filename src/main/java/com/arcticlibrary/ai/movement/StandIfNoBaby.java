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

import java.util.*;

public class StandIfNoBaby<E extends PathAwareEntity & SittableEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(1)
                .hasMemory(MemoryModuleType.MOBS);
    }

    boolean prevBaby = false;
    boolean hasBaby;
    @Override
    protected boolean shouldRun(ServerWorld level, E entity) {
        List<AnimalEntity> targets = level.getEntitiesByClass(AnimalEntity.class, entity.getBoundingBox().expand(2), PassiveEntity::isBaby);
        hasBaby = !targets.isEmpty();
        return prevBaby != hasBaby;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        prevBaby = hasBaby;
        if (!hasBaby) entity.setSitting(false);
    }
}
