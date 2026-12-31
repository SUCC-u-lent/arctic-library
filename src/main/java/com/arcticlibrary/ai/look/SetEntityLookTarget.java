//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.look;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;

import java.util.List;
import java.util.function.Predicate;

public class SetEntityLookTarget<E extends MobEntity> extends ExtendedBehaviour<E> {
	Predicate<LivingEntity> targetPredicate = (e)->true;
	public SetEntityLookTarget<E> setPredicate(Predicate<LivingEntity> targetPredicate)
	{
		this.targetPredicate = targetPredicate;
		return this;
	}
	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of(
			Pair.of(MemoryModuleType.LOOK_TARGET, MemoryModuleState.VALUE_ABSENT),
			Pair.of(MemoryModuleType.VISIBLE_MOBS, MemoryModuleState.VALUE_PRESENT)
		);
	}

	LivingEntity target;

	@Override
	protected boolean shouldRun(ServerWorld level, E entity) {
		var visibleMobs = entity.getBrain().getOptionalMemory(MemoryModuleType.VISIBLE_MOBS).orElse(null);
		if (visibleMobs == null) return false;
		LivingEntity closestEntity = visibleMobs.stream(targetPredicate).findFirst().orElse(null);
		if (closestEntity == null) return false;
		this.target = closestEntity;
		return this.target.isAlive() && !this.target.isRemoved() && entity.squaredDistanceTo(this.target) <= 64;
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		entity.getBrain().remember(MemoryModuleType.LOOK_TARGET, new EntityLookTarget(this.target, true));
	}
}