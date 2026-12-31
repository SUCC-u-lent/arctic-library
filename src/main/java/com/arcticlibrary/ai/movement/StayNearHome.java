//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.*;
import java.util.function.Function;

public class StayNearHome<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
	protected Function<E, Float> roamDistance = (e)-> (float) e.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE);

	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of(
			Pair.of(MemoryModuleType.WALK_TARGET, MemoryModuleState.VALUE_PRESENT),
			Pair.of(MemoryModuleType.HOME, MemoryModuleState.VALUE_PRESENT),
			Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.VALUE_ABSENT)
		);
	}

	public StayNearHome<E> setRoamDistance(float distance) {
		this.roamDistance = (e)->distance;
		return this;
	}
	public StayNearHome<E> setRoamDistance(Function<E, Float> function) {
		this.roamDistance = function;
		return this;
	}

	float maxRoamDistance;
	@Override
	protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
		if (!super.doStartCheck(level, entity, gameTime)) return false;
		GlobalPos globalPos = BrainUtils.getMemory(entity, MemoryModuleType.HOME);
		WalkTarget walkTarget = BrainUtils.getMemory(entity, MemoryModuleType.WALK_TARGET);
		Objects.requireNonNull(globalPos);
		Objects.requireNonNull(walkTarget);
		if (!globalPos.dimension().equals(level.getRegistryKey())) return false;
		this.maxRoamDistance = roamDistance.apply(entity);
		return walkTarget.getLookTarget().getPos().distanceTo(globalPos.pos().toCenterPos()) > maxRoamDistance;
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		ServerWorld level = (ServerWorld)entity.getWorld();
		GlobalPos globalPos = BrainUtils.getMemory(entity, MemoryModuleType.HOME);
		WalkTarget walkTarget = BrainUtils.getMemory(entity, MemoryModuleType.WALK_TARGET);
		Objects.requireNonNull(globalPos);
		Objects.requireNonNull(walkTarget);
		if (!globalPos.dimension().equals(level.getRegistryKey())) return;
		Vec3d targetPos = walkTarget.getLookTarget().getPos();
		Vec3d homePos = globalPos.pos().toCenterPos();
		Vec3d dir = targetPos.subtract(homePos).normalize();
		Vec3d correctedPosition = homePos.add(dir.multiply(this.maxRoamDistance));
		BlockPos correctedBlockPos = BlockPos.ofFloored(correctedPosition.x,correctedPosition.y,correctedPosition.z);
		BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(correctedBlockPos, walkTarget.getSpeed(), walkTarget.getCompletionRange()));
	}
}