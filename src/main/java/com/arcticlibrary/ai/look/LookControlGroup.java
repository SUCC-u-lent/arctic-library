//Human Made, AI Edited (0 created, 2 deleted, 1 modified)
package com.arcticlibrary.ai.look;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.FirstApplicableBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.OneRandomBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.custom.target.SetPlayerLookTarget;
import net.tslat.smartbrainlib.api.core.behaviour.custom.target.SetRandomLookTarget;

import java.util.function.Predicate;

@SuppressWarnings("unchecked")
public class LookControlGroup {
	public static final int LOOK_CHANGE_COOLDOWN = 40;
	/**
	 * Creates a look control group for the mob. If allowEntityLooking is true, the mob will have a chance to look at nearby players. Otherwise, it will only look at random targets.
	 * @param allowEntityLooking Whether the mob should have a chance to look at nearby players.
	 * @return A look control group for the mob.
	 * @param <E> The type of the mob entity.
	 * @see SetPlayerLookTarget
	 * @see SetRandomLookTarget
	 * @see ClearLookTarget
	 * @see FirstApplicableBehaviour
	 * @see OneRandomBehaviour
	 */
	public static <E extends MobEntity> ExtendedBehaviour<E> create(boolean allowEntityLooking)
	{
		if (allowEntityLooking)
			return new FirstApplicableBehaviour<E>(
				new OneRandomBehaviour<E>(
					new SetPlayerLookTarget<E>(),
					new SetEntityLookTarget<>(),
					new SetRandomLookTarget<E>()
				).startCondition((e)->e.getRandom().nextFloat() <= 0.6f),
				new ClearLookTarget<E>()
			).cooldownFor((e)->LOOK_CHANGE_COOLDOWN + e.getRandom().nextInt(LOOK_CHANGE_COOLDOWN)); // Cooldown to prevent the mob from constantly switching look targets, which can look unnatural.
		return new FirstApplicableBehaviour<E>(
			new OneRandomBehaviour<E>(
				new SetRandomLookTarget<E>()
			).startCondition((e)->e.getRandom().nextFloat() <= 0.6f),
			new ClearLookTarget<E>()
		).cooldownFor((e)->LOOK_CHANGE_COOLDOWN + e.getRandom().nextInt(LOOK_CHANGE_COOLDOWN)); // Cooldown to prevent the mob from constantly switching look targets, which can look unnatural.
	}

	public static <E extends MobEntity> ExtendedBehaviour<? super E> createPredicate(boolean allowEntityLooking, Predicate<LivingEntity> lookPredicate) {
		if (!allowEntityLooking) return create(false);
		return new FirstApplicableBehaviour<E>(
			new OneRandomBehaviour<E>(
				new SetEntityLookTarget<>()
					.setPredicate(lookPredicate),
				new SetPlayerLookTarget<E>()
					.lookPredicate((e,a)->lookPredicate.test(a)),
				new SetRandomLookTarget<E>()
			).startCondition((e)->e.getRandom().nextFloat() <= 0.6f),
			new ClearLookTarget<E>()
		).cooldownFor((e)->LOOK_CHANGE_COOLDOWN + e.getRandom().nextInt(LOOK_CHANGE_COOLDOWN)); // Cooldown to prevent the mob from constantly switching look targets, which can look unnatural.
	}
}