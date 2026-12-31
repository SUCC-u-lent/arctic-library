//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.ai.attack;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.tslat.smartbrainlib.api.core.behaviour.DelayedBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class BreakObstructions<E extends LivingEntity & CustomAnimatedEntity> extends DelayedBehaviour<E> {

    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(1)
                .usesMemory(MemoryModuleType.WALK_TARGET);
    }
    String animationName;
    public BreakObstructions(String animationName,int effectDelay, int runTime) {
        super(effectDelay);
        this.animationName = animationName;
        runFor(e->runTime);
    }

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        return entity.horizontalCollision;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        entity.sendAnimation(animationName);
        BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET); // Clear walk target.
    }

    @Override
    protected void tick(E entity) {
        super.tick(entity);
        if (BrainUtils.hasMemory(entity, MemoryModuleType.WALK_TARGET))
            BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET); // Clear walk target.
        // Cant walk while sweeping.
    }

    @Override
    protected void doDelayedAction(E entity) {
        super.doDelayedAction(entity);
        breakAround(entity);
    }

    public static void breakAround(LivingEntity entity) {
        Box breakBox = entity.getBoundingBox().expand(entity.getScale(), 0, entity.getScale());
        Iterable<VoxelShape> blocks = entity.getWorld().getBlockCollisions(entity, breakBox);
        for (VoxelShape shape : blocks) {
            BlockPos blockPos = BlockPos.ofFloored(shape.getBoundingBox().getCenter());
            BlockState blockState = entity.getWorld().getBlockState(blockPos);
            if (blockState.getHardness(entity.getWorld(), blockPos) < 0) continue;
            if (!entity.getWorld().getFluidState(blockPos).isEmpty()) continue;
            entity.getWorld().breakBlock(blockPos, false, entity);
        }
    }
}
