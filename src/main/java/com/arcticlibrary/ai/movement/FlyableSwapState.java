//Human Made, AI Edited (0 created, 0 deleted, 5 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.mojang.datafixers.util.Unit;
import com.arcticlibrary.ai.ArcticMemories;
import com.arcticlibrary.entity.FlyingEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class FlyableSwapState<E extends LivingEntity & FlyingEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(1)
                .noMemory(ArcticMemories.STATE_COOLDOWN.get());
    }
    double chance;
    int tickCheckRate = 120;
    public FlyableSwapState(double chance) {
        super();
        this.chance = chance;
    }

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        return Math.random() <= chance / tickCheckRate;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        entity.setFlying(!entity.isFlying());
        BrainUtils.setForgettableMemory(entity, ArcticMemories.STATE_COOLDOWN.get(), Unit.INSTANCE, 1200);
    }
}
