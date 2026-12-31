//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.ai.attack;

import com.mojang.datafixers.types.Func;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import com.arcticlibrary.utils.EntityUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.task.LookTargetUtil;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.function.Function;

public class RadialThrowAttack<E extends MobEntity & CustomAnimatedEntity> extends ChasingMeleeAttack<E> {
    String animationName;
    Function<E, Vec3d> attackCenter = (e)->Vec3d.fromPolar(0, e.getYaw())
            .multiply(1.5) // Where the scythe hits the ground.
            .multiply(e.getScale())
            .add(e.getPos());
    public RadialThrowAttack(String animationName, int damageDelay, int runTime, Function<E, Vec3d> attackCenter) {
        super(damageDelay);
        this.attackCenter = attackCenter;
        this.animationName = animationName;
        this.runFor(e->runTime);
        this.attackInterval(e->runTime - damageDelay); // Else it starts again before the animation is done.
    }
    public RadialThrowAttack(String animationName, int damageDelay, int runTime) {
        super(damageDelay);
        this.animationName = animationName;
        this.runFor(e->runTime);
        this.attackInterval(e->runTime - damageDelay); // Else it starts again before the animation is done.
    }

    @Override
    protected void start(E entity) {
        LookTargetUtil.lookAt(entity, this.target);
        entity.sendAnimation(animationName);
    }

    @Override
    protected void doDelayedAction(E entity) {
        super.doDelayedAction(entity);
        Vec3d attackCenter = this.attackCenter.apply(entity);
        float effectRadius = 4 * entity.getScale();
        float throwForce = 1.4f * entity.getScale();

        List<LivingEntity> affectedEntities = EntityUtils.getEntities(LivingEntity.class, entity.getWorld(), e->entity.canTarget(e) && !e.getUuid().equals(entity.getUuid()) && e.squaredDistanceTo(attackCenter) <= effectRadius * effectRadius);
        for (LivingEntity affectedEntity : affectedEntities) {
            EntityAttributeInstance resistanceAttributeInstance = affectedEntity.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
            double knockbackAmplifier = 1 - (resistanceAttributeInstance != null ? Math.clamp(resistanceAttributeInstance.getValue(),0.0, 1.0) : 0);
            if (knockbackAmplifier <= 0) continue; // Not gonna apply force anyway so dont bother.
            Vec3d throwDirection = affectedEntity.getPos().subtract(attackCenter).normalize();
            Vec3d awayFromEntity = affectedEntity.getPos().subtract(entity.getPos()).multiply(1, 0, 1).normalize();
            double awayAmount = throwDirection.dotProduct(awayFromEntity);
            if (awayAmount < 0) throwDirection = throwDirection.subtract(awayFromEntity.multiply(awayAmount * 2)); // Between her and the scythe, flip it so it never throws towards her.
            Vec3d throwVelocity = throwDirection
                    .add(0,0.1,0)
                    .multiply(throwForce * knockbackAmplifier);
            affectedEntity.addVelocity(throwVelocity);
            affectedEntity.velocityModified = true; // Players move themselves, without this they never get told.
        }
    }
}
