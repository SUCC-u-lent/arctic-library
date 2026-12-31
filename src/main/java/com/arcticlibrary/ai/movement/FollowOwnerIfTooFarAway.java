//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.ai.movement;

import com.arcticlibrary.entity.SittableEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.*;

public class FollowOwnerIfTooFarAway<E extends PathAwareEntity & Tameable> extends FollowEntity<E, LivingEntity> {
    protected LivingEntity owner = null;

    public FollowOwnerIfTooFarAway() {
        following(this::getOwner);
        teleportToTargetAfter(24);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerWorld world, E entity) {
        this.owner = entity.getOwner();
        if (this.owner == null) return false;
        if (entity instanceof SittableEntity se && se.isSitting()) return false; // Block teleport if sitting.
        double teleportDist = this.teleportDistance.apply(entity, this.owner) / 2;
        return super.checkExtraStartConditions(world, entity) || entity.squaredDistanceTo(this.owner) >= teleportDist * teleportDist;
    }

    protected LivingEntity getOwner(E entity) {
        if (this.owner != null && (this.owner.isRemoved() || !this.owner.getUuid().equals(entity.getOwnerUuid())))
            this.owner = null;
        if (this.owner == null)
            this.owner = entity.getOwner();
        return this.owner;
    }
}