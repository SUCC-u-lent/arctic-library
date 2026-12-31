//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.ai.targeting;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.utils.EntityUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;
import java.util.function.Predicate;

public class SetWorldTargetByClass<E extends MobEntity, T extends LivingEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return List.of(
                Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.VALUE_ABSENT)
        );
    }

    Predicate<T> entityPredicate = (t)-> !t.isRemoved() && !t.isDead() && t.getHealth() > 0;
    public SetWorldTargetByClass<E,T> setTargetPredicate(Predicate<T> predicate){
        this.entityPredicate = predicate;
        return this;
    }

    Class<T> targetClass;
    public SetWorldTargetByClass(Class<T> clazz) {
        this.targetClass = clazz;
    }


    T target;

    @Override
    protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
        this.target = EntityUtils.getNearestEntity(targetClass, entity.getPos(), level, entityPredicate);
        return super.doStartCheck(level, entity, gameTime) && this.target != null;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        if (target != null)
            BrainUtils.setMemory(entity, MemoryModuleType.ATTACK_TARGET, this.target);
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        this.target = null;
    }
}
