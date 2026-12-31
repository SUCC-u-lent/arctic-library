//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.entity;

import net.minecraft.entity.LivingEntity;

public interface HungerableEntity {
    default boolean canFoodHeal() {
        return ((LivingEntity)this).getHealth() > 0.0F && ((LivingEntity)this).getHealth() < ((LivingEntity)this).getMaxHealth();
    }

    EntityHungerManager getHungerManager();
}
