//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.math.GlobalPos;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class MarkHomePos<E extends PathAwareEntity> extends ExtendedBehaviour<E> {
	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of(
			Pair.of(MemoryModuleType.HOME, MemoryModuleState.VALUE_ABSENT)
		);
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		BrainUtils.setMemory(entity, MemoryModuleType.HOME, new GlobalPos(entity.getWorld().getRegistryKey(), entity.getBlockPos()));
	}
}