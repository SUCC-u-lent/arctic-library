//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import java.util.*;
import java.util.function.*;

import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.chunk.*;
import org.jetbrains.annotations.*;

public class HpaBirdPathNodeMaker extends HpaPathNodeMaker {
    private final Map<Long, Boolean> freeCache = new HashMap<>();

    @Override
    public void init(ChunkCache cachedWorld, MobEntity entity) {
        super.init(cachedWorld, entity);
        this.freeCache.clear();
    }
    @Override
    public void clear() {
        this.freeCache.clear();
        super.clear();
    }

    /** Nodes are the lowest corner of the entity's body, this converts a feet position to that corner. */
    public BlockPos toNodePos(double x, double y, double z) {
        return BlockPos.ofFloored(x - entityBlockXSize * 0.5 + 0.5, y, z - entityBlockZSize * 0.5 + 0.5);
    }

    /** True if every chunk section the body touches is only air, so the blocks don't need checking. */
    private boolean isInEmptySections(int x, int y, int z) {
        boolean foundSection = false;
        for (int cx = x >> 4; cx <= (x + entityBlockXSize - 1) >> 4; cx++) {
            for (int cz = z >> 4; cz <= (z + entityBlockZSize - 1) >> 4; cz++) {
                for (int cy = y >> 4; cy <= (y + entityBlockYSize - 1) >> 4; cy++) {
                    ChunkSection section = getSectionForPos(new BlockPos(cx << 4, cy << 4, cz << 4));
                    if (section == null) continue;
                    if (!section.isEmpty()) return false;
                    foundSection = true;
                }
            }
        }
        return foundSection;
    }

    private ChunkSection getSectionForPos(BlockPos pos) {
        World world = this.entity.getWorld();
        ChunkPos chunkPos = new ChunkPos(pos);
        if (!world.isChunkLoaded(chunkPos.x,chunkPos.z)) return null;
        Chunk chunk = world.getChunk(chunkPos.x,chunkPos.z);
        int chunkSectionIndex = chunk.getSectionIndex(pos.getY());
        int chunkSectionArrayLength = chunk.getSectionArray().length;
        if (chunkSectionIndex >= 0 && chunkSectionIndex < chunkSectionArrayLength)
            return chunk.getSection(chunkSectionIndex);
        return null;
    }

    public boolean isFree(int x, int y, int z) {
        long k = BlockPos.asLong(x, y, z);
        Boolean cached = freeCache.get(k);
        if (cached != null) return cached;

        if (isInEmptySections(x, y, z)) {
            freeCache.put(k, true);
            return true;
        }

        boolean free = true;
        outer:
        for (int i = 0; i < entityBlockXSize; i++) {
            for (int j = 0; j < entityBlockYSize; j++) {
                for (int l = 0; l < entityBlockZSize; l++) {
                    PathNodeType t = context.getNodeType(x + i, y + j, z + l);
                    if (entity.getPathfindingPenalty(t) < 0.0F) {
                        free = false;
                        break outer;
                    }
                }
            }
        }
        freeCache.put(k, free);
        return free;
    }
    public void getCoarseSuccessors(BlockPos pos, BiConsumer<BlockPos, Double> out) {
        int spacing = getSpacing();
        for (Direction d : Direction.values()) {
            int x = pos.getX(), y = pos.getY(), z = pos.getZ();
            double cost = 0;
            boolean ok = true;
            for (int i = 0; i < spacing; i++) {
                x += d.getOffsetX();
                y += d.getOffsetY();
                z += d.getOffsetZ();
                if (!isFree(x, y, z)) { ok = false; break; }
                float pen = entity.getPathfindingPenalty(context.getNodeType(x, y, z));
                cost += 1.0 + Math.max(0.0F, pen);
            }
            if (ok) out.accept(new BlockPos(x, y, z), cost);
        }
    }
    public boolean lineFree(BlockPos a, BlockPos b) {
        int dx = b.getX() - a.getX(), dy = b.getY() - a.getY(), dz = b.getZ() - a.getZ();
        int steps = 2 * Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        for (int t = 1; t < steps; t++) {
            int x = a.getX() + Math.round((float) dx * t / steps);
            int y = a.getY() + Math.round((float) dy * t / steps);
            int z = a.getZ() + Math.round((float) dz * t / steps);
            if (!isFree(x, y, z)) return false;
        }
        return true;
    }
}