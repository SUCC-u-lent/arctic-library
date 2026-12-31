//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.vehicle;

import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

public interface GrabbingEntity {
    // if null release last passenger.
    default void grab(@Nullable Entity target) {
        Entity thisEntity = (Entity) this;
        if (target == null) {
            if (thisEntity.getPassengerList().isEmpty()) return;
            Entity lastPassenger = thisEntity.getPassengerList().getLast();
            lastPassenger.stopRiding();
            return;
        }
        target.startRiding(thisEntity, true);
    }
}
