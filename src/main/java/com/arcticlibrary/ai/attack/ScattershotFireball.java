//Human Made, AI Edited (0 created, 0 deleted, 5 modified)
package com.arcticlibrary.ai.attack;

import com.arcticlibrary.entity.ShootingEntity;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import com.arcticlibrary.utils.Vec3dUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.function.*;

public class ScattershotFireball<E extends MobEntity & CustomAnimatedEntity & ShootingEntity> extends AnimatedFireball<E> {

    protected BiFunction<E, LivingEntity, Integer> fireballsToShoot = (e,t)->e.getRandom().nextBetween(4,6);
    protected Function<E, Double> scatterIntensity = (e)-> (double) e.getRandom().nextBetween(14,20);
    protected BiFunction<E, Vec3d, Vec3d> scatterMethod = (entity,dir) -> {
        double uncertainty = (this.scatterIntensity.apply(entity) - entity.getWorld().getDifficulty().getId() * 4);
        Random random = Random.create();
        return dir.add(
                random.nextTriangular(0.0F, 0.0172275 * uncertainty),
                random.nextTriangular(0.0F, 0.0172275 * uncertainty),
                random.nextTriangular(0.0F, 0.0172275 * uncertainty)
        );
    };

    public ScattershotFireball(int delayTicks) {
        super(delayTicks);
    }

    public ScattershotFireball<E> fireballsToShoot(int num) { this.fireballsToShoot = (e,t)->num; return this; }
    public ScattershotFireball<E> scatterIntensity(double num) { this.scatterIntensity = (e)->num; return this; }

    public ScattershotFireball<E> fireballsToShoot(BiFunction<E, LivingEntity, Integer> func) { this.fireballsToShoot = func; return this; }
    public ScattershotFireball<E> scatterIntensity(Function<E, Double> func) { this.scatterIntensity = func; return this; }
    public ScattershotFireball<E> scatterMethod(BiFunction<E, Vec3d, Vec3d> func) { this.scatterMethod = func; return this; }

    private Vec3d applyScatter(E entity, Vec3d dir) {
        return scatterMethod.apply(entity,dir);
    }

    @Override
    protected boolean shoot(E entity, LivingEntity target) {
        Vec3d shootOrigin = entity.getEyePos().add(entity.getRotationVec(1.0f).multiply(entity.getWidth()));
        Vec3d dir = Vec3dUtils.direction(shootOrigin,target.getEyePos()).multiply(2);
        int fireballCount = this.fireballsToShoot.apply(entity,target);
        boolean wasSuccess = false;
        for (int i = 0; i < fireballCount; i++) {
            Vec3d instanceDir = applyScatter(entity,dir);
            FireballEntity fireballEntity = new FireballEntity(entity.getWorld(), entity, instanceDir, this.fireballStrength.apply(entity, target)) {
                @Override
                protected boolean canHit(Entity entity) {
                    if (entity instanceof FireballEntity f && this.getOwner() != null && f.getOwner() != null && this.getOwner().getUuid().equals(f.getOwner().getUuid())) return false;
                    if (this.getOwner() != null && this.getOwner().getUuid().equals(entity.getUuid())) return false;
                    return super.canHit(entity);
                }
            };
            fireballEntity.setPosition(shootOrigin);
            fireballEntity.setOwner(entity);
            entity.playSound(SoundEvents.ENTITY_GHAST_SHOOT);
            if (entity.getWorld().spawnEntity(fireballEntity)) wasSuccess = true;
        }
        return wasSuccess;
    }
}
