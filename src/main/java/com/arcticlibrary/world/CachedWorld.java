//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.world;

import net.minecraft.entity.Entity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class CachedWorld {
    private static final Map<World, CachedWorld> CACHED_WORLDS =
            new IdentityHashMap<>();

    public static CachedWorld getFor(World world) {
        return CACHED_WORLDS.computeIfAbsent(world, CachedWorld::new);
    }

    public static void remove(World world) {
        CACHED_WORLDS.remove(world);
    }

    private record BoxKey(
            double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ
    ) {
        BoxKey(Box box) {
            this(
                    box.minX, box.minY, box.minZ,
                    box.maxX, box.maxY, box.maxZ
            );
        }

        boolean contains(Box box) {
            return minX <= box.minX && minY <= box.minY && minZ <= box.minZ
                    && maxX >= box.maxX && maxY >= box.maxY && maxZ >= box.maxZ;
        }
    }

    private record CollisionCheck(Entity entity, BoxKey box) {}

    private final World world;
    private long executionTick;

    private final Map<CollisionCheck, List<VoxelShape>> collisionChecks =
            new HashMap<>();

    public CachedWorld(World world) {
        this.world = world;
        this.executionTick = world.getTime();
    }

    public List<VoxelShape> getBlockCollisions(Entity entity, Box searchBox) {
        // Invalidate cache when the world advances.
        long tick = world.getTime();

        if (tick != executionTick) {
            collisionChecks.clear();
            executionTick = tick;
        }

        BoxKey requestedBox = new BoxKey(searchBox);
        CollisionCheck requested = new CollisionCheck(entity, requestedBox);

        List<VoxelShape> exact = collisionChecks.get(requested);

        if (exact != null) {
            return exact;
        }

        Map.Entry<CollisionCheck, List<VoxelShape>> bestMatch = getCollisionCheckListEntry(entity, searchBox);
        if (bestMatch != null) {
            List<VoxelShape> filtered = new ArrayList<>();

            for (VoxelShape shape : bestMatch.getValue()) {
                for (Box shapeBox : shape.getBoundingBoxes()) {
                    if (shapeBox.intersects(searchBox)) {
                        filtered.add(shape);
                        break;
                    }
                }
            }

            List<VoxelShape> result = List.copyOf(filtered);
            collisionChecks.put(requested, result);

            return result;
        }
        List<VoxelShape> results = new ArrayList<>();

        world.getBlockCollisions(entity, searchBox)
                .forEach(results::add);

        List<VoxelShape> result = List.copyOf(results);
        collisionChecks.put(requested, result);

        return result;
    }

    private Map.@Nullable Entry<CollisionCheck, List<VoxelShape>> getCollisionCheckListEntry(Entity entity, Box searchBox) {
        Map.Entry<CollisionCheck, List<VoxelShape>> bestMatch = null;
        double bestVolume = Double.MAX_VALUE;

        for (var entry : collisionChecks.entrySet()) {
            CollisionCheck cached = entry.getKey();

            if (cached.entity() != entity) continue;

            BoxKey cachedBox = cached.box();

            if (!cachedBox.contains(searchBox)) continue;

            double volume =
                    (cachedBox.maxX() - cachedBox.minX())
                            * (cachedBox.maxY() - cachedBox.minY())
                            * (cachedBox.maxZ() - cachedBox.minZ());

            if (volume < bestVolume) {
                bestVolume = volume;
                bestMatch = entry;
            }
        }
        return bestMatch;
    }

    public World getWorld() {
        return world;
    }
}
