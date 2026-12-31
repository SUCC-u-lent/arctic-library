//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.mixin.entity;

import net.minecraft.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor("dimensions")
    EntityDimensions arctic$getDimensions();
}
