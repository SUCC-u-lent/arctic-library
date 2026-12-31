//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.ai.movement;

import com.arcticlibrary.utils.TableUtils;
import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;
import java.util.function.ToIntBiFunction;

public class SetWalkTargetToOrbitAttackTarget<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of(
			Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.VALUE_PRESENT),
			Pair.of(MemoryModuleType.WALK_TARGET, MemoryModuleState.VALUE_ABSENT)
		);
	}
	protected ToIntBiFunction<E, LivingEntity> heightAbove = (owner, target) -> 20;
	protected ToIntBiFunction<E,LivingEntity> minCircleDistance = (owner, target) -> 20;

	public SetWalkTargetToOrbitAttackTarget<E> heightAbove(ToIntBiFunction<E, LivingEntity> heightAbove) {
		this.heightAbove = heightAbove;
		return this;
	}
	public SetWalkTargetToOrbitAttackTarget<E> minCircleDistance(ToIntBiFunction<E, LivingEntity> minCircleDistance) {
		this.minCircleDistance = minCircleDistance;
		return this;
	}
	LivingEntity target;
	Direction targetDirection;
	Vec3d targetPosition;

	@Override
	protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
		Direction[] directions = Direction.values();
		this.targetDirection = TableUtils.getRandomElement(directions);
		this.target = BrainUtils.getTargetOfEntity(entity);
		if (super.doStartCheck(level, entity, gameTime) && this.target != null && this.target.isPartOfGame() && this.target.canTakeDamage()) {
			Vec3d entityPosition = entity.getPos();
			this.targetPosition = null;
			int minCircleDistance = this.minCircleDistance.applyAsInt(entity,target);
			int maxCircleDistance = minCircleDistance * 4;
			for (int i = minCircleDistance; i < maxCircleDistance; i++) {
				Vec3d offsetPosition = entityPosition.add(Vec3d.of(this.targetDirection.getVector().multiply(i)));
				int surfaceY = surfaceY(entity.getWorld(), (int) Math.round(offsetPosition.x), (int) Math.round(offsetPosition.z));
				if (surfaceY == Integer.MIN_VALUE) targetPosition = new Vec3d(
					offsetPosition.x,
					this.heightAbove.applyAsInt(entity,target),
					offsetPosition.z
				);
			}
			return this.targetPosition != null;
		}
		return false;
	}

	protected int surfaceY(World world,int x, int z) {
		int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
		return top <= world.getBottomY() + 1 ? Integer.MIN_VALUE : top;
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(this.targetPosition, 0, 1));
	}
}