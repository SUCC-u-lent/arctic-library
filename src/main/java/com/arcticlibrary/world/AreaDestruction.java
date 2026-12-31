//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.world;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.core.jmx.Server;

import java.util.*;

public class AreaDestruction {
    final List<BlockPos> targetBlocks;
    final ServerWorld serverWorld;
    final Entity destroyer;
    int index = 0;
    AreaDestruction(List<BlockPos> targetBlocks, ServerWorld serverWorld, Entity destroyer) {
        this.targetBlocks = targetBlocks;
        this.serverWorld = serverWorld;
        this.destroyer = destroyer;
    }
    private static final int BLOCKS_PER_TICK = 200;
    private static final ArrayDeque<AreaDestruction> TASKS = new ArrayDeque<>();

    public static void add(List<BlockPos> targetBlocks, ServerWorld serverWorld, Entity destroyer) {
        TASKS.add(new AreaDestruction(targetBlocks,serverWorld,destroyer));
    }
    public static void tick(ServerWorld world) {
        int broken = 0;
        int checks = BLOCKS_PER_TICK * 5;

        Iterator<AreaDestruction> it = TASKS.iterator();
        while (it.hasNext() && broken < BLOCKS_PER_TICK && checks > 0) {
            AreaDestruction task = it.next();
            if (!task.serverWorld.getRegistryKey().equals(world.getRegistryKey())) continue;

            while (task.index < task.targetBlocks.size() && broken < BLOCKS_PER_TICK && checks-- > 0) {
                BlockPos pos = task.targetBlocks.get(task.index++);
                boolean didBreak = world.setBlockState(pos, Blocks.AIR.getDefaultState());
                if (didBreak) broken++;
            }

            if (task.index >= task.targetBlocks.size()) it.remove();
        }
    }
}
