//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.entity;

import com.arcticlibrary.utils.Vec3dUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.sound.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public interface ShootingEntity {
    SoundEvent getShootSound();
    EntityType<? extends ProjectileEntity> getProjectileType();
    default boolean applyScatter() { return false; }
    default int getExplosionPower() { return 1; }
    default float getScatterStrength() { return 14; }
    default int getScatterDifficultyScaling() { return 4; }
    /** Where the projectile comes out. */
    default Vec3d getShootOrigin() {
        Entity entity = (Entity) this;
        return entity.getEyePos().add(entity.getRotationVec(1.0f).multiply(entity.getWidth()));
    }

    default boolean shootAtFacing() {
        Entity entity = (Entity) this;
        return this.shootAt( entity.getRotationVec(1.0f).multiply(5) );
    }
    default boolean shootInDirection(Vec3d direction) {
        var entity = (LivingEntity & ShootingEntity) this;
        double uncertainty = (this.getScatterStrength() - entity.getWorld().getDifficulty().getId() * this.getScatterDifficultyScaling());
        Random random = Random.create();
        Vec3d shootOrigin = this.getShootOrigin();
        Vec3d dir = Vec3dUtils.direction(shootOrigin, shootOrigin.add(direction.multiply(5))).multiply(2);

        if (this.applyScatter()) dir = dir.add(
                random.nextTriangular(0.0F, 0.0172275 * uncertainty),
                random.nextTriangular(0.0F, 0.0172275 * uncertainty),
                random.nextTriangular(0.0F, 0.0172275 * uncertainty)
        );

        FireballEntity fireballEntity = new FireballEntity(entity.getWorld(), entity, dir, this.getExplosionPower());
        fireballEntity.setPosition(shootOrigin);
        fireballEntity.setVelocity(dir); // The constructor only uses the direction, it would start out almost still.
        entity.playSound(this.getShootSound());
        return entity.getWorld().spawnEntity(fireballEntity);
    }
    default boolean shootAt(Entity entity) {
        return this.shootAt( entity.getPos() );
    }
    default boolean shootAt(Vec3d targetImpactLocation) {
        var entity = (LivingEntity & ShootingEntity) this;
        double uncertainty = (this.getScatterStrength() - entity.getWorld().getDifficulty().getId() * this.getScatterDifficultyScaling());
        Random random = Random.create();
        Vec3d shootOrigin = entity.getEyePos().add(entity.getRotationVec(1.0f).multiply(entity.getWidth()));
        Vec3d dir = Vec3dUtils.direction(shootOrigin, targetImpactLocation).multiply(2);

        if (this.applyScatter()) dir = dir.add(
            random.nextTriangular(0.0F, 0.0172275 * uncertainty),
            random.nextTriangular(0.0F, 0.0172275 * uncertainty),
            random.nextTriangular(0.0F, 0.0172275 * uncertainty)
        );

        FireballEntity fireballEntity = new FireballEntity(entity.getWorld(), entity, dir, this.getExplosionPower());
        fireballEntity.setPosition(shootOrigin);
        entity.playSound(this.getShootSound());
        return entity.getWorld().spawnEntity(fireballEntity);
    }
}
