//Human Made, AI Edited (0 created, 1 deleted, 6 modified)
package com.arcticlibrary.ai.sitting;

import com.arcticlibrary.ai.OnExecuteBehavior;
import com.arcticlibrary.entity.*;
import com.arcticlibrary.utils.TickUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.tslat.smartbrainlib.api.core.behaviour.*;
import net.tslat.smartbrainlib.api.core.behaviour.custom.misc.Idle;

public class SittingGroup {
	public static <E extends LivingEntity & SittableEntity> ExtendedBehaviour<E> create(float chance)
	{
		return new FirstApplicableBehaviour<E>(
			// Note: chancePerSecond here divides the value by 20 to produce a number that will cause the resulting chance to be per second
			// e.g Start chance of 20% per second
			new SittingStart<E>(TickUtils.chancePerSecond(0.2f)), // 20% chance to start per second
			new Idle<>().startCondition(e->e instanceof SittableEntity se && se.isSitting() && (!(e instanceof FlyingEntity f) || !f.isFlying())).runFor(e->e.getRandom().nextBetween(30,60)*20), // force wait 30-60 seconds before end can run
			new SittingEnd<E>(TickUtils.chancePerSecond(0.7f)) // 70% chance to start per second
		).startCondition(e->Math.random() <= chance);
	}

	public static ExtendedBehaviour<? extends MobEntity> createFight() {
		return new FirstApplicableBehaviour<>(
			new OnExecuteBehavior<>(e->{
				if (e instanceof SittableEntity se && se.isSitting()) se.setSitting( false );
			})
		);
	}
}