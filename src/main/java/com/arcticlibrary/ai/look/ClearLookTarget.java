//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.look;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class ClearLookTarget<E extends LivingEntity> extends ExtendedBehaviour<E> {
	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of(
			Pair.of(MemoryModuleType.LOOK_TARGET, MemoryModuleState.VALUE_PRESENT)
		);
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		BrainUtils.clearMemory(entity, MemoryModuleType.LOOK_TARGET);
	}
}