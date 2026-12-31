//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.ai.targeting;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.ArcticLibrary;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;
import java.util.function.*;

public class InvalidateSetAttackTarget<E extends MobEntity> extends ExtendedBehaviour<E> {
	private static final List<Pair<MemoryModuleType<?>, MemoryModuleState>> MEMORY_REQUIREMENTS = ObjectArrayList.of(Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.VALUE_PRESENT), Pair.of(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE, MemoryModuleState.REGISTERED));

	protected Consumer<E> onInvalidate = (e)->{};
	protected BiPredicate<E, LivingEntity> invalidTargetPredicate = createDefaultInvalidatePredicate();
	protected long pathfindingAttentionSpan = 200;

	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return MEMORY_REQUIREMENTS;
	}

	public static <E extends MobEntity> BiFunction<E, LivingEntity, Double> createDefaultGiveUpRange() {
		return (e,t)->e.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE);
	}
	public static <E extends MobEntity> BiPredicate<E, LivingEntity> createDefaultInvalidatePredicate()
	{
		return (entity, target) -> (target instanceof PlayerEntity player && player.getAbilities().invulnerable) || (entity.getAttributes().hasAttribute(EntityAttributes.GENERIC_FOLLOW_RANGE) && entity.squaredDistanceTo(target) >= Math.pow(createDefaultGiveUpRange().apply(entity,target), 2));
	}

	/**
	 * Sets a custom predicate to invalidate the attack target if none of the previous checks invalidate it first.<br>
	 * Overrides the default player gamemode check
	 */
	public InvalidateSetAttackTarget<E> invalidateIf(BiPredicate<E, LivingEntity> predicate) {
		this.invalidTargetPredicate = predicate;

		return this;
	}

	public InvalidateSetAttackTarget<E> onInvalidate(Consumer<E> onInvalidate) {
		this.onInvalidate = onInvalidate;
		return this;
	}

	/**
	 * Skips the check to see if the entity has been unable to path to its target for a while
	 */
	public InvalidateSetAttackTarget<E> ignoreFailedPathfinding() {
		return stopTryingToPathAfter(0);
	}

	/**
	 * Sets the attention span for the brain owner's pathfinding. If the entity has been unable to find a good path to
	 * the target after this time, it will invalidate the target.
	 */
	public InvalidateSetAttackTarget<E> stopTryingToPathAfter(long ticks) {
		this.pathfindingAttentionSpan = ticks;

		return this;
	}

	@Override
	protected void start(E entity) {
		LivingEntity target = BrainUtils.getTargetOfEntity(entity);

		if (target == null)
			return;

//		ArcticLibrary.LOGGER.warn("Removing target if any are true. isInvalidTarget={}, cannotAttack={}, isTiredOfPathing={}",
//				isTargetInvalid(entity,target), !canAttack(entity,target), isTiredOfPathing(entity));
		if (isTargetInvalid(entity, target) || !canAttack(entity, target) ||
			isTiredOfPathing(entity)) {
			BrainUtils.clearMemory(entity, MemoryModuleType.ATTACK_TARGET);
			BrainUtils.clearMemory(entity, MemoryModuleType.LOOK_TARGET);
			this.onInvalidate.accept(entity);
		}
	}

	protected boolean isTargetInvalid(E entity, LivingEntity target) {
		if (entity.getWorld() != target.getWorld())
			return true;

		return target.isDead() || target.isRemoved();
	}

	protected boolean canAttack(E entity, LivingEntity target) {
		return entity.canTarget(target)
			&& !this.invalidTargetPredicate.test(entity,target);
	}

	protected boolean isTiredOfPathing(E entity) {
		if (this.pathfindingAttentionSpan <= 0)
			return false;

		Long time = BrainUtils.getMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);

		return time != null && entity.getWorld().getTime() - time > this.pathfindingAttentionSpan;
	}
}