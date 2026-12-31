//Human Made, AI Edited (0 created, 0 deleted, 6 modified)
package com.arcticlibrary.ai.attack;

import com.arcticlibrary.ArcticLibrary;
import com.arcticlibrary.ai.movement.DashTowardsAttackTarget;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.Objects;

public class DashTowardsDistantAttackTarget<E extends LivingEntity & CustomAnimatedEntity> extends DashTowardsAttackTarget<E> {
    public DashTowardsDistantAttackTarget(String animationTerm, int leapTime, int landingTime, int runTime) {
        super(animationTerm, leapTime, landingTime, runTime);
    }

    public DashTowardsDistantAttackTarget(String animationTerm, int leapTime, int landingTime, int runTime, boolean breakObstructions) {
        super(animationTerm, leapTime, landingTime, runTime, breakObstructions);
    }

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        LivingEntity target = BrainUtils.getTargetOfEntity(entity);
        double dashDistance = Objects.requireNonNull(entity.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE)).getValue() / 2;
        dashDistance *= entity.getScale();
        if (target != null)
            ArcticLibrary.LOGGER.info("Remaining Distance before dash: {}/{}", entity.squaredDistanceTo(target), dashDistance * dashDistance);
        return super.shouldRun(world, entity) && target != null && entity.squaredDistanceTo(target) >= dashDistance * dashDistance;
    }
}
