//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.custom.path.SetRandomWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class PanicSetWalkTarget<E extends PathAwareEntity> extends SetRandomWalkTarget<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return List.of(
                Pair.of(MemoryModuleType.WALK_TARGET, MemoryModuleState.REGISTERED),
                Pair.of(MemoryModuleType.HURT_BY, MemoryModuleState.VALUE_PRESENT)
        );
    }

    public PanicSetWalkTarget() {
        this.cooldownFor(e->1);
    }

    @Override
    protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
        boolean shouldRun = entity.getRandom().nextBetween(0,5)<=4;
        if (!BrainUtils.hasMemory(entity, MemoryModuleType.WALK_TARGET)) shouldRun = true;
        return super.doStartCheck(level, entity, gameTime) && shouldRun;
    }
}
