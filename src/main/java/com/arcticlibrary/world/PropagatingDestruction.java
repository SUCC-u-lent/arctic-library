//Human Made, AI Edited (2 created, 2 deleted, 10 modified)
package com.arcticlibrary.world;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;

import java.util.*;
import java.util.function.BiPredicate;

public class PropagatingDestruction {
    final BlockPos rootPos;
    final ServerWorld serverWorld;
    final Entity destroyer;
    final Queue<BlockPos> queue = new ArrayDeque<>();
    final Set<BlockPos> found = new HashSet<>(); // Every block has up to 6 neighbours that find it, but it only has to break once.
    final BiPredicate<BlockPos, BlockState> removePredicate;
    int index = 0;
    PropagatingDestruction(BlockPos rootPos, ServerWorld serverWorld, Entity destroyer, BiPredicate<BlockPos, BlockState> removePredicate) {
        this.rootPos = rootPos;
        this.serverWorld = serverWorld;
        this.destroyer = destroyer;
        this.removePredicate = removePredicate;
        this.queue.add(rootPos);
        this.found.add(rootPos);
    }
    private static final int BLOCKS_PER_TICK = 200;
    private static final ArrayDeque<PropagatingDestruction> TASKS = new ArrayDeque<>();

    public static void add(BlockPos rootPos, ServerWorld serverWorld, Entity destroyer, BiPredicate<BlockPos, BlockState> removePredicate) {
        TASKS.add(new PropagatingDestruction(rootPos,serverWorld,destroyer, removePredicate));
    }
    public static void tick(ServerWorld world) {
        TASKS.removeIf(task->task.serverWorld.getServer() != world.getServer()); // Left over from a world that got closed.
        int checks = Math.max(BLOCKS_PER_TICK / Math.max(TASKS.size(),1),1);

        for (PropagatingDestruction task : TASKS.clone()) {
            if (task.serverWorld != world) continue; // Every world ticks this.
            int broken = 0;
            while (!task.queue.isEmpty() && checks > broken) {
                BlockPos pos = task.queue.poll();
                boolean broke = world.getBlockState(pos).isAir() ||
                        world.setBlockState(pos, Blocks.AIR.getDefaultState());
                if (broke) {
                    broken++;
                    for (Direction direction : Direction.values()) {
                        BlockPos blockPos = pos.offset(direction);
                        BlockState blockState = world.getBlockState(blockPos);
                        if (task.removePredicate.test(blockPos,blockState) && task.found.add(blockPos)) task.queue.add(blockPos);
                    }
                    ArcticLibrary.LOGGER.info("Destroying {}",pos);
                }
            }
            if (task.queue.isEmpty()) TASKS.remove(task);
        }
    }
}
