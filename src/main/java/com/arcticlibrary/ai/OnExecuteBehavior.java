//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;

import java.util.List;
import java.util.function.Consumer;

/** Has no condition by default and will execute the supplied consumers when activated */
public class OnExecuteBehavior<E extends LivingEntity> extends ExtendedBehaviour<E> {
	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return List.of();
	}

	Consumer<E>[] consumers;
	@SafeVarargs
	public OnExecuteBehavior(Consumer<E> consumer, Consumer<E>... others)
	{
		//noinspection unchecked
		this.consumers = new Consumer[others.length + 1];
		this.consumers[0] = consumer;
		System.arraycopy(others, 0, this.consumers, 1, others.length);
	}


	@Override
	protected void start(E entity) {
		super.start(entity);
		for (Consumer<E> consumer : this.consumers) {
			consumer.accept(entity);
		}
	}
}