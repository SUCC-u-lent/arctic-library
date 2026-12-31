//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.entity;

import net.minecraft.entity.Entity;

public interface FlyingEntity {
    boolean isFlying();
    default void setFlying(boolean flying) {
        if (!flying && !requiresNoGravityWhileWalking()) ((Entity)this).setNoGravity(false);
    }
    default boolean requiresNoGravityWhileWalking() { return false; }

    default boolean isGrounded() {
        Entity entity = (Entity) this;
        return entity.isOnGround() || !entity.getWorld().isSpaceEmpty(entity, entity.getBoundingBox().offset(0, -0.2, 0));
    }
}
