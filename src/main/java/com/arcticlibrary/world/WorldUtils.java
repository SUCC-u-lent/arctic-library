//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.world;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.FuzzyPositions;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import java.util.*;
import java.util.function.*;

public class WorldUtils {

    public static void destroyBlocks(List<BlockPos> targetBlocks, ServerWorld serverWorld, Entity destroyer) {
        if (targetBlocks.isEmpty()) return;
        AreaDestruction.add(targetBlocks, serverWorld, destroyer);
    }
    public static void destroyConnected(BlockPos rootPos, ServerWorld serverWorld, Entity destroyer, BiPredicate<BlockPos, BlockState> removePredicate) {
        PropagatingDestruction.add(rootPos, serverWorld, destroyer, removePredicate);
    }

    public static void Register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            AreaDestruction.tick(world);
            PropagatingDestruction.tick(world);
        });
    }

    /**
     * Gets the surface Y at the specified position
     * @implNote The return value is set to {@link Float#MIN_VALUE} if there is no blocks below.
     */
    public static float getSurfaceY(World world, Vec3d pos) {
        float value = world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) pos.x, (int) pos.z);
        if (value == world.getBottomY()) return Float.MIN_VALUE;
        return value;
    }

    public static BlockPos downWhile(WorldAccess world, BlockPos pos, int minY, Predicate<BlockPos> condition) {
        if (!condition.test(pos)) {
            return pos;
        } else {
            BlockPos blockPos;
            for(blockPos = pos.down(); blockPos.getY() > minY && blockPos.getY() >= world.getBottomY() && condition.test(blockPos); blockPos = blockPos.down()) {}
            return blockPos;
        }
    }
    public static BlockPos upWhile(WorldAccess world, BlockPos pos, int maxY, Predicate<BlockPos> condition) {
        if (!condition.test(pos)) {
            return pos;
        } else {
            BlockPos blockPos;
            for(blockPos = pos.up(); blockPos.getY() < maxY && blockPos.getY() <= world.getTopY() && condition.test(blockPos); blockPos = blockPos.up()) {}
            return blockPos;
        }
    }

    public static BlockPos getNearestSurface(WorldAccess worldAccess, BlockPos blockPos, int verticalDistance) {
        if (worldAccess.isAir(blockPos) && !worldAccess.isAir(blockPos.down())) return blockPos;
        BlockPos upPos = upWhile(worldAccess, blockPos, blockPos.getY() + verticalDistance, e->!(worldAccess.isAir(e) && !worldAccess.isAir(e.down())));
        BlockPos downPos = downWhile(worldAccess, blockPos, blockPos.getY() - verticalDistance, e->!(worldAccess.isAir(e) && !worldAccess.isAir(e.down())));
        if (upPos.getSquaredDistance(blockPos) < downPos.getSquaredDistance(blockPos)) return upPos;
        return downPos;
    }
}
