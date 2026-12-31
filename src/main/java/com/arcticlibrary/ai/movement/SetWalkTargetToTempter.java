//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.entity.TemptableEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.FixedNearestVisibleLivingEntities;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public class SetWalkTargetToTempter<E extends LivingEntity & TemptableEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(3)
                .hasMemory(MemoryModuleType.VISIBLE_MOBS)
                .noMemory(MemoryModuleType.WALK_TARGET)
                .usesMemory(MemoryModuleType.LOOK_TARGET);
    }

    LivingEntity target;

    private boolean isHoldingItem(LivingEntity entity, Predicate<ItemStack> itemPredicate) {
        ItemStack mainhandStack = entity.getMainHandStack();
        ItemStack offhandStack = entity.getOffHandStack();
        if (mainhandStack == null) mainhandStack = ItemStack.EMPTY;
        if (offhandStack == null) offhandStack = ItemStack.EMPTY;
        if (!mainhandStack.isEmpty() && itemPredicate.test(mainhandStack)) return true;
        return !offhandStack.isEmpty() && itemPredicate.test(offhandStack);
    }

    @Override protected boolean shouldRun(ServerWorld world, E entity) {
        LivingTargetCache visibleMobs = BrainUtils.memoryOrDefault(entity, MemoryModuleType.VISIBLE_MOBS, ()-> new FixedNearestVisibleLivingEntities(entity, List.of()));
        this.target = visibleMobs.stream(e -> entity.canBeTemptedBy(e) && isHoldingItem(e, entity::isTemptItem))
                .filter(e->e.isAlive() && e.isPartOfGame())
                .min(Comparator.comparing(entity::distanceTo))
                .orElse(null);
        return this.target != null && this.target.isAlive() && this.target.isPartOfGame();
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        this.target = null;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(this.target, 1, 2));
        BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new EntityLookTarget(this.target, true));
    }
}
