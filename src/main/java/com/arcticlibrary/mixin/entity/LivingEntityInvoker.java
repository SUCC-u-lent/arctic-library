//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.mixin.entity;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;

@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
    @Invoker("getHandSwingDuration")
    int arctic$getHandSwingDuration();
}
