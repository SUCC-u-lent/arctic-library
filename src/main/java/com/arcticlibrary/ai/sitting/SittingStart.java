//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.ai.sitting;

import com.arcticlibrary.entity.*;
import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;

import java.util.List;

public class SittingStart<E extends LivingEntity & SittableEntity> extends ExtendedBehaviour<E> {
	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of(
			Pair.of(MemoryModuleType.WALK_TARGET, MemoryModuleState.VALUE_ABSENT)
		);
	}

	float chance;
	public SittingStart(float chance){ this.chance = Math.clamp(chance,0,1); }

	@Override
	protected boolean shouldRun(ServerWorld level, E entity) {
		if (entity instanceof FlyingEntity flying && flying.isFlying()) return false; // Cant sit while flying.
		return super.shouldRun(level, entity) && Math.random() <= chance && !entity.isSitting();
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		entity.setSitting(true);
	}
}