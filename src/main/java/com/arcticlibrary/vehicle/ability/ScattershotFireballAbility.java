//Human Made, AI Edited (0 created, 1 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.entity.ShootingEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public class ScattershotFireballAbility extends ShootFireballAbility {
    private static final int MIN_FIREBALLS = 4;
    private static final int MAX_FIREBALLS = 6;
    private static final double SPEED = 2;

    /** Has to be different to the normal fireball, abilities with the same id count as the same ability. */
    @Override
    protected AbilityId createId() {
        return new AbilityId("scattershot_fireball");
    }

    @Override
    protected Identifier createIcon() {
        return Identifier.ofVanilla("textures/item/blaze_powder.png");
    }

    @Override
    protected int createCooldownTicks() {
        return 60;
    }

    @Override
    protected boolean canAdd(Entity entity) {
        return super.canAdd(entity) && entity instanceof LivingEntity;
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        if (!pressed) return false;
        var shootEntity = (LivingEntity & ShootingEntity) entity;
        Vec3d shootOrigin = shootEntity.getShootOrigin();
        Vec3d lookDirection = player.getRotationVec(1.0f);
        // Same aiming as the normal fireball, towards whatever is under the crosshair.
        Vec3d toTarget = getAimedPos(entity, player, lookDirection).subtract(shootOrigin);
        boolean isInFront = toTarget.dotProduct(lookDirection) > 1;
        Vec3d velocity = (isInFront ? toTarget.normalize() : lookDirection).multiply(SPEED);

        int fireballCount = shootEntity.getRandom().nextBetween(MIN_FIREBALLS, MAX_FIREBALLS);
        boolean wasSuccess = false;
        for (int i = 0; i < fireballCount; i++)
            if (shootFireball(shootEntity, shootOrigin, applyScatter(shootEntity, velocity))) wasSuccess = true;
        if (wasSuccess) shootEntity.playSound(shootEntity.getShootSound());
        return wasSuccess;
    }

    private static <E extends LivingEntity & ShootingEntity> Vec3d applyScatter(E entity, Vec3d velocity) {
        Random random = entity.getRandom();
        double scatter = 0.0172275 * entity.getScatterStrength();
        return velocity.add(
                random.nextTriangular(0.0F, scatter),
                random.nextTriangular(0.0F, scatter),
                random.nextTriangular(0.0F, scatter)
        );
    }

    private static <E extends LivingEntity & ShootingEntity> boolean shootFireball(E shooter, Vec3d origin, Vec3d velocity) {
        FireballEntity fireballEntity = new FireballEntity(shooter.getWorld(), shooter, velocity, shooter.getExplosionPower()) {
            @Override
            protected boolean canHit(Entity target) {
                // They all start in the same spot, so they can't be allowed to hit each other, the shooter or its riders.
                if (target instanceof FireballEntity f && f.getOwner() == shooter) return false;
                if (target.isConnectedThroughVehicle(shooter)) return false;
                return super.canHit(target);
            }
        };
        fireballEntity.setPosition(origin);
        fireballEntity.setVelocity(velocity); // The constructor only uses the direction, it would start out almost still.
        return shooter.getWorld().spawnEntity(fireballEntity);
    }
}
