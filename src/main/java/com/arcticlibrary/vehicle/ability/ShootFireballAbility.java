//Human Made, AI Edited (0 created, 1 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.entity.ShootingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

public class ShootFireballAbility extends VehicleAbility {
    private static final double AIM_RANGE = 128;

    @Override
    protected AbilityId createId() {
        return new AbilityId("shoot_fireball");
    }

    @Override
    protected Identifier createIcon() {
        return Identifier.ofVanilla("textures/item/fire_charge.png");
    }

    @Override
    protected Activation createActivation() {
        return Activation.PRESS;
    }

    @Override
    protected int createCooldownTicks() {
        return 30;
    }

    @Override
    protected boolean canAdd(Entity entity) {
        return entity instanceof ShootingEntity;
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        if (!pressed) return false;
        var shootEntity = (Entity & ShootingEntity) entity;
        Vec3d lookDirection = player.getRotationVec(1.0f);
        // It isn't shot from the rider's eyes, so it has to aim at whatever is under the crosshair to hit it.
        Vec3d toTarget = getAimedPos(entity, player, lookDirection).subtract(shootEntity.getShootOrigin());
        boolean isInFront = toTarget.dotProduct(lookDirection) > 1;
        Vec3d shootDirection = isInFront ? toTarget.normalize() : lookDirection;
        return shootEntity.shootInDirection(shootDirection);
    }

    /** The block or entity under the rider's crosshair. */
    protected static Vec3d getAimedPos(Entity entity, PlayerEntity player, Vec3d lookDirection) {
        Vec3d cameraOffset = entity instanceof AbilityVehicle vehicle ? vehicle.getCameraOffset(player) : Vec3d.ZERO;
        Vec3d start = (entity instanceof AbilityVehicle vehicle
                ? vehicle.getAbilityInstance().getAimStart(entity, player)
                : player.getEyePos())
                .add(cameraOffset);
        Vec3d end = start.add(lookDirection.multiply(AIM_RANGE));

        HitResult blockHit = entity.getWorld().raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, entity));
        if (blockHit.getType() != HitResult.Type.MISS) end = blockHit.getPos();

        EntityHitResult entityHit = ProjectileUtil.raycast(
                player, start, end, new Box(start, end).expand(1),
                e -> !e.isSpectator() && e.canHit() && !e.isConnectedThroughVehicle(entity),
                start.squaredDistanceTo(end)
        );
        return entityHit != null ? entityHit.getPos() : end;
    }

    @Override
    protected void start(Entity entity, PlayerEntity player) {

    }

    @Override
    protected void tick(Entity entity, PlayerEntity player) {

    }

    @Override
    protected void stop(Entity entity, PlayerEntity player) {

    }
}
