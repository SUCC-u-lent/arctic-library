//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.scaled;

import com.google.common.collect.*;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.profiler.*;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ScaledPathNodeNavigator extends PathNodeNavigator {
    int followRangeMultiplier;
    public ScaledPathNodeNavigator(PathNodeMaker pathNodeMaker, int range) {
        this(pathNodeMaker, range, 2);
    }

    public ScaledPathNodeNavigator(PathNodeMaker pathNodeMaker, int range, int followRangeMultiplier) {
        super(pathNodeMaker, range);
        this.followRangeMultiplier = followRangeMultiplier;
    }

    @Nullable
    public Path findPathToAny(ChunkCache world, MobEntity mob, Set<BlockPos> positions, float followRange, int distance, float rangeMultiplier) {
        try{
            return super.findPathToAny(world,mob,positions,followRange * Math.max(this.followRangeMultiplier,1), distance, rangeMultiplier);
        }catch (Exception ignored) {} return super.findPathToAny(world,mob,positions,followRange,distance,rangeMultiplier);
    }
}
