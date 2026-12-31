//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.mixin.ai;

import net.minecraft.entity.ai.control.*;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LookControl.class)
public interface LookControlAccessor {
    @Accessor("entity")
    MobEntity arctic$getEntity();
}
