//Human Made, AI Edited (6 created, 40 deleted, 15 modified)
package com.arcticlibrary.utils;

import com.arcticlibrary.wall_walking.WallTilt;
import com.arcticlibrary.ai.targeting.InvalidateSetAttackTarget;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.VehicleInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class EntityUtils {
    public static <A extends Entity & Tameable> boolean isOwnerAndOrTame(A entity, Entity target) {
        // checks if A is tamed to B or if the owner of A also owns B
        LivingEntity owner = entity.getOwner();
        if (owner == null || target == null) return false;
        return owner.getUuid().equals(target.getUuid()) // Target is owner.
            || (
                    target instanceof Tameable t && t.getOwner() != null
                && t.getOwner().getUuid().equals(owner.getUuid())
            );
    }

    private static Stream<Entity> getWorldEntities(World world) {
        List<Entity> entities = new ArrayList<>();
        if (world instanceof ServerWorld serverWorld) serverWorld.iterateEntities().forEach(entities::add);
        else ((ClientWorld)world).getEntities().forEach(entities::add);
        return entities.stream();
    }
    private static <T extends Entity> Stream<T> filterEntitiesByClass(Class<T> clazz, Stream<Entity> stream) {
        return stream.map(e->{try{return clazz.cast(e);}catch(Exception ignored){}return null;})
                .filter(Objects::nonNull);
    }

    public static <T extends Entity> List<T> getEntities(Class<T> clazz, World world, Predicate<T> predicate) {
        return filterEntitiesByClass(clazz, getWorldEntities(world))
                .filter(predicate)
                .toList();
    }
    public static <T extends Entity> T getNearestEntity(Class<T> clazz, Vec3d position, World world, Predicate<T> predicate) {
        return filterEntitiesByClass(clazz, getWorldEntities(world))
                .filter(predicate)
                .min(Comparator.comparing(e->e.squaredDistanceTo(position)))
                .orElse(null);
    }

    public static <T extends Entity> T getEntity(Class<T> clazz, World world, UUID uuid) {
        if (uuid == null || world == null) return null;
        // Looks it up directly, instead of going over every entity in the world.
        if (world instanceof ServerWorld serverWorld) {
            Entity entity = serverWorld.getEntity(uuid);
            return clazz.isInstance(entity) ? clazz.cast(entity) : null;
        }
        return filterEntitiesByClass(clazz, getWorldEntities(world))
                .filter(e->e.getUuid().equals(uuid))
                .findFirst()
                .orElse(null);
    }

    public static <E extends LivingEntity & VehicleInventory> boolean tryEquip(E entity, EquipmentSlot slot, Item item) {
        ItemStack itemStack = entity.getInventory()
                .stream()
                .filter(e->e.isOf(item))
                .findFirst()
                .orElse(null);
        if (itemStack == null || itemStack.isEmpty()) return false;
        entity.equipStack(slot,itemStack);
        return true;
    }

    public static boolean playerOrPlayerTamePredicate(MobEntity entity, LivingEntity target) {
        if (!InvalidateSetAttackTarget.createDefaultInvalidatePredicate().test(entity, target)) return false;
        if (target instanceof PlayerEntity) return true;
        return target instanceof Tameable t && t.getOwner() instanceof PlayerEntity;
    }

    public static boolean invalidateIsPassenger(MobEntity entity, LivingEntity target) {
        if (!InvalidateSetAttackTarget.createDefaultInvalidatePredicate().test(entity,target)) return false;
        return entity.hasPassenger(target);
    }

    /** Finds a spot on the surface where the entity fits, for things that are way too big to just put next to someone. */
    public static Vec3d findOpenSpot(ServerWorld world, Vec3d near, Entity entity) {
        int radius = MathHelper.ceil(entity.getWidth() / 2);
        Vec3d best = near;
        double bestDifference = Double.MAX_VALUE;
        for (int distance = radius + 8; distance <= radius + 40; distance += 8) {
            for (int i = 0; i < 12; i++) {
                Vec3d spot = near.add(Vec3d.fromPolar(0, i * 30).multiply(distance));
                int x = MathHelper.floor(spot.x), z = MathHelper.floor(spot.z);
                int y = world.getBottomY();
                // On top of the highest thing below it, so there's always room.
                for (int blockX = x - radius; blockX <= x + radius; blockX++) {
                    for (int blockZ = z - radius; blockZ <= z + radius; blockZ++) {
                        world.getChunk(blockX >> 4, blockZ >> 4); // Doesn't know the height otherwise.
                        y = Math.max(y, world.getTopY(Heightmap.Type.MOTION_BLOCKING, blockX, blockZ));
                    }
                }
                double difference = Math.abs(y - near.y);
                if (y <= world.getBottomY() || difference >= bestDifference) continue;
                best = new Vec3d(spot.x, y, spot.z);
                bestDifference = difference;
            }
            if (bestDifference <= 4) break; // Good enough, else it keeps looking further away.
        }
        return best;
    }

    public static Entity getAttackerOrAttacking(LivingEntity owner) {
        if (owner == null) return null;
        return owner.getAttacker() != null ? owner.getAttacker() : owner.getAttacking();
    }

    /** How far it moved this tick, relative to its body. z is forward (or up a wall), x is left. getVelocity isn't reliable on the client. */
    public static Vec3d getLocalMovement(Entity entity) {
        if (entity.hasVehicle()) return Vec3d.ZERO;
        WallTilt tilt = WallTilt.of(entity);
        if (tilt != null && tilt.getWall() != null && !entity.isOnGround()) {
            // Up is towards the wall for something that stands on it.
            Vec3d climbed = tilt.getWallNormal().multiply(entity.prevY - entity.getY());
            return climbed.add(entity.getX() - entity.prevX, 0, entity.getZ() - entity.prevZ).rotateY((float)Math.toRadians(entity.getBodyYaw()));
        }
        Vec3d movement = new Vec3d(entity.getX() - entity.prevX, 0, entity.getZ() - entity.prevZ).rotateY((float)Math.toRadians(entity.getBodyYaw()));
        if (entity instanceof LivingEntity living && !entity.isOnGround() && living.isClimbing()) return movement.add(0, 0, entity.getY() - entity.prevY);
        return movement;
    }
}
