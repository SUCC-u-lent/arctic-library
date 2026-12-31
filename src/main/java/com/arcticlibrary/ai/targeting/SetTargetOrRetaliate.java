//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai.targeting;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.util.*;

import java.util.*;
import java.util.function.*;

public class SetTargetOrRetaliate<E extends MobEntity> extends ExtendedBehaviour<E> {
	private static final List<Pair<MemoryModuleType<?>, MemoryModuleState>> MEMORY_REQUIREMENTS = ObjectArrayList.of(
		Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleState.VALUE_ABSENT),
		Pair.of(MemoryModuleType.HURT_BY, MemoryModuleState.REGISTERED),
		Pair.of(MemoryModuleType.NEAREST_ATTACKABLE, MemoryModuleState.REGISTERED),
		Pair.of(MemoryModuleType.VISIBLE_MOBS, MemoryModuleState.REGISTERED)
	);

	protected final List<Pair<EntityType<? extends LivingEntity>, Float>> targetPriorities = List.of();

	public static <E extends MobEntity> BiPredicate<E,LivingEntity> getDefaultAttackablePredicate(){ return (e,t)->t!=null && e != t && !e.getUuid().equals(t.getUuid()) && (!(t instanceof PlayerEntity player) || !player.getAbilities().invulnerable) &&t.canTakeDamage()&&e.canTarget(t); }
	public static <E extends MobEntity> BiPredicate<E,LivingEntity> getDefaultAlertAlliesPredicate(){ return (e,t)->false; }
	public static <E extends MobEntity> BiPredicate<E,LivingEntity> getDefaultAllyPredicatePredicate(){ return (owner,ally)->{
		if (!owner.getClass().isAssignableFrom(ally.getClass()) || BrainUtils.getTargetOfEntity(ally) != null)
			return false;

		if (owner instanceof Tameable pet && pet.getOwner() != ((Tameable)ally).getOwner())
			return false;

		Entity lastHurtBy = BrainUtils.getMemory(ally, MemoryModuleType.HURT_BY_ENTITY);

		return lastHurtBy == null || !ally.isTeammate(lastHurtBy);
	}; }
	public static <E extends MobEntity> Function<E, Double> getDefaultRangeSupplier(){ return (e)->e.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE); }

	public BiPredicate<E, LivingEntity> attackablePredicate = getDefaultAttackablePredicate();
	public BiPredicate<E, LivingEntity> alertAlliesPredicate = getDefaultAlertAlliesPredicate();
	public BiPredicate<E, LivingEntity> allyPredicate = getDefaultAllyPredicatePredicate();
	public Function<E, Double> rangeSupplier = getDefaultRangeSupplier();

	public SetTargetOrRetaliate<E> setAttackablePredicate(BiPredicate<E, LivingEntity> predicate)
	{
		this.attackablePredicate = predicate;
		return this;
	}

	public SetTargetOrRetaliate<E> setAlertAlliesPredicate(BiPredicate<E,LivingEntity> predicate)
	{
		this.alertAlliesPredicate = predicate;
		return this;
	}

	public SetTargetOrRetaliate<E> setAllyPredicate(BiPredicate<E,LivingEntity> predicate)
	{
		this.allyPredicate = predicate;
		return this;
	}

	public SetTargetOrRetaliate<E> setRange(Function<E, Double> rangeSupplier)
	{
		this.rangeSupplier = rangeSupplier;
		return this;
	}

	public SetTargetOrRetaliate<E> setRange(double range)
	{
		this.rangeSupplier = (e)->range;
		return this;
	}

	@Override
	protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
		return MEMORY_REQUIREMENTS;
	}

	private LivingEntity target;

	@Override
	protected boolean doStartCheck(ServerWorld level, E entity, long gameTime) {
		if (!super.doStartCheck(level, entity, gameTime)) return false;
		this.target = getTarget(entity,this.attackablePredicate, this.targetPriorities);
		return this.target != null; // If null it means it doesn't pass isTargetValid
	}

	@Override
	protected void start(E entity) {
		super.start(entity);
		BrainUtils.setTargetOfEntity(entity, this.target);
		BrainUtils.clearMemory(entity, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
		if (alertAlliesPredicate.test(entity,this.target) && entity.getWorld() instanceof ServerWorld serverWorld)
			alertAllies(serverWorld, entity);

		this.target = null;
	}

	protected void alertAllies(ServerWorld level, E owner) {
		double followRange = this.rangeSupplier.apply(owner);

		for (LivingEntity ally : EntityRetrievalUtil.<LivingEntity>getEntities(level, owner.getBoundingBox().expand(followRange, 10, followRange),
			entity -> entity != owner && entity instanceof LivingEntity livingEntity && this.allyPredicate.test(owner, livingEntity))) {
			BrainUtils.setTargetOfEntity(ally, this.target);
		}
	}

	private static <E extends MobEntity> LivingEntity getTarget(E entity, BiPredicate<E, LivingEntity> attackablePredicate,List<Pair<EntityType<? extends LivingEntity>, Float>> priorities) {
		List<LivingEntity> eligableTargets = new ArrayList<>();
		eligableTargets.add(BrainUtils.getMemory(entity, MemoryModuleType.NEAREST_ATTACKABLE));
		eligableTargets.add(
			BrainUtils.getMemory(entity, MemoryModuleType.HURT_BY) == null ? null :
			Objects.requireNonNull(BrainUtils.getMemory(entity, MemoryModuleType.HURT_BY)).getAttacker() instanceof LivingEntity le
			? le
			: null
		);
		eligableTargets.addAll(BrainUtils.getMemory(entity, MemoryModuleType.VISIBLE_MOBS) == null ? List.of() : Objects.requireNonNull(BrainUtils.getMemory(entity, MemoryModuleType.VISIBLE_MOBS)).stream(LivingEntity::isAlive).toList());
		eligableTargets = new ArrayList<>(eligableTargets.stream().distinct().toList());
		eligableTargets.removeIf(t->!isTargetValid(entity,t,attackablePredicate));
		eligableTargets.sort(Comparator.comparingDouble(e->
			priorities.stream()
				.filter(t->e instanceof LivingEntity target && target.getType().equals(t.getFirst()))
				.map(Pair::getSecond)
				.findFirst()
				.orElse(0F)
		).reversed());
		return eligableTargets.stream().findFirst().orElse(null);
	}
	private static <E extends MobEntity> boolean isTargetValid(E entity, LivingEntity target, BiPredicate<E, LivingEntity> attackablePredicate)
	{
		return target != null &&
			target.isAlive() &&
			target.canTakeDamage() &&
			target.isPartOfGame() &&
			entity.canTarget(target) &&
			!entity.isTeammate(target) &&
			attackablePredicate.test(entity,target);
	}
}