//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.entity.SleepableEntity;
import net.minecraft.block.*;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.registry.SBLMemoryTypes;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.*;

public class MoveToNearbyBed<E extends PathAwareEntity & SleepableEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(2)
                .hasMemory(SBLMemoryTypes.NEARBY_BLOCKS.get())
                .usesMemory(MemoryModuleType.WALK_TARGET);
    }

    Pair<BlockPos, BlockState> bedPos = null;

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        this.bedPos = BrainUtils.memoryOrDefault(entity, SBLMemoryTypes.NEARBY_BLOCKS.get(), ArrayList::new)
                .stream()
                .filter(p->p.getSecond().isIn(BlockTags.BEDS) && !p.getSecond().get(BedBlock.OCCUPIED))
                .filter(p->p.getSecond().isIn(BlockTags.BEDS) && p.getSecond().get(BedBlock.PART) == BedPart.HEAD)
                .min(Comparator.comparing(c->c.getFirst().getSquaredDistance(entity.getBlockPos())))
                .orElse(null);
        return super.shouldRun(world, entity) && this.bedPos != null && entity.isSleepingHours();
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(this.bedPos.getFirst(), 1.5f, 0));
    }
}
