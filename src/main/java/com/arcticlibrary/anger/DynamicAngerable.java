//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.anger;

import net.minecraft.entity.Entity;

import java.util.UUID;

public interface DynamicAngerable {
    AngerManager getAngerManager();
    default void increaseAngerOf(Entity entity, float amount) {
        this.getAngerManager().increaseAngerOf(entity, amount);
    }
    default void setAngerOf(Entity entity, float amount) {
        this.getAngerManager().setAngerOf(entity, amount);
    }

    default void increaseAngerOf(UUID uuid, float amount) {
        this.getAngerManager().increaseAngerOf(uuid, amount);
    }
    default void setAngerOf(UUID uuid, float amount) {
        this.getAngerManager().setAngerOf(uuid, amount);
    }

    default boolean isAngry() { return this.getAngerManager().isAngry(); }
    default float getAngerOf(Entity entity) {
        return this.getAngerManager().getAngerOf(entity);
    }

    default float getAngerOf(UUID uuid) {
        return this.getAngerManager().getAngerOf(uuid);
    }
}
