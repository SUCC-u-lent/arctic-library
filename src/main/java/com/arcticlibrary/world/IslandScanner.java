//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.world;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.*;

public final class IslandScanner {
    private IslandScanner() {}

    public record Result(
            boolean found,
            boolean truncated,
            Vec3d center,
            double radius,
            int cells,
            int topY,
            int step,
            List<int[]> footprint
    ) {
        static Result none() {
            return new Result(false, false, Vec3d.ZERO, 0, 0, 0, 1, List.of());
        }
    }

    private record ScanKey(RegistryKey<World> dimension, int cellX, int cellZ, int step, int searchRadius, int maxRadius, int maxCells) {}

    private record Cached(Result result, long time) {}

    private static final long CACHE_TICKS = 20;
    private static final int CACHE_ENTRIES = 32;

    private static final Map<ScanKey, Cached> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ScanKey, Cached> eldest) {
            return size() > CACHE_ENTRIES;
        }
    };

    public static void clearCache() {
        CACHE.clear();
    }

    public static Result scan(World world, BlockPos origin, int step, int searchRadius, int maxRadius, int maxCells) {
        ScanKey key = new ScanKey(
                world.getRegistryKey(),
                Math.floorDiv(origin.getX(), step),
                Math.floorDiv(origin.getZ(), step),
                step, searchRadius, maxRadius, maxCells);

        long now = world.getTime();
        Cached cached = CACHE.get(key);
        if (cached != null && now - cached.time() < CACHE_TICKS) return cached.result();

        Result result = compute(world, origin, step, searchRadius, maxRadius, maxCells);
        CACHE.put(key, new Cached(result, now));
        return result;
    }

    private static Result compute(World world, BlockPos origin, int step, int searchRadius, int maxRadius, int maxCells) {
        int bottomY = world.getBottomY();

        int[] start = null;
        int ringMax = searchRadius / step;
        int ox = Math.floorDiv(origin.getX(), step);
        int oz = Math.floorDiv(origin.getZ(), step);
        outer:
        for (int ring = 0; ring <= ringMax; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    if (surfaceY(world, (ox + dx) * step, (oz + dz) * step, bottomY) != Integer.MIN_VALUE) {
                        start = new int[]{ox + dx, oz + dz};
                        break outer;
                    }
                }
            }
        }
        if (start == null) return Result.none();

        Set<Long> visited = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(pack(start[0], start[1]));

        int minX = start[0], maxX = start[0], minZ = start[1], maxZ = start[1];
        int topY = Integer.MIN_VALUE;
        boolean truncated = false;
        int maxCellDist = maxRadius / step;

        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            int y = surfaceY(world, c[0] * step, c[1] * step, bottomY);
            if (y != Integer.MIN_VALUE) topY = Math.max(topY, y);

            minX = Math.min(minX, c[0]); maxX = Math.max(maxX, c[0]);
            minZ = Math.min(minZ, c[1]); maxZ = Math.max(maxZ, c[1]);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    int nx = c[0] + dx, nz = c[1] + dz;
                    long key = pack(nx, nz);
                    if (visited.contains(key)) continue;
                    if (surfaceY(world, nx * step, nz * step, bottomY) == Integer.MIN_VALUE) continue;

                    if (Math.max(Math.abs(nx - start[0]), Math.abs(nz - start[1])) > maxCellDist
                            || visited.size() >= maxCells) {
                        truncated = true;
                        continue;
                    }
                    visited.add(key);
                    queue.add(new int[]{nx, nz});
                }
            }
        }

        double cx = (minX + maxX + 1) * 0.5 * step;
        double cz = (minZ + maxZ + 1) * 0.5 * step;
        double maxDistSq = 0;
        for (long key : visited) {
            double x = (int) (key >> 32) * (double) step + step * 0.5;
            double z = (int) key * (double) step + step * 0.5;
            double ddx = x - cx, ddz = z - cz;
            maxDistSq = Math.max(maxDistSq, ddx * ddx + ddz * ddz);
        }
        double radius = Math.sqrt(maxDistSq) + step;

        List<int[]> footprint = new ArrayList<>(visited.size());
        for (long key : visited) {
            footprint.add(new int[]{(int) (key >> 32), (int) key});
        }

        return new Result(true, truncated, new Vec3d(cx, topY, cz), radius, visited.size(), topY, step, footprint);
    }

    public static float scaleFor(Result r, double baseRadius, double margin) {
        return (float) Math.max(1.0, (r.radius() * margin) / baseRadius);
    }

    private static int surfaceY(World world, int x, int z, int bottomY) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return Integer.MIN_VALUE;
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
        return y <= bottomY ? Integer.MIN_VALUE : y;
    }

    private static long pack(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}