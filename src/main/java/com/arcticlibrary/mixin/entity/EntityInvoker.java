//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.entity;

import net.minecraft.entity.*;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;

@Mixin(Entity.class)
public interface EntityInvoker {
    @Invoker("getPassengerAttachmentPos")
    Vec3d arctic$getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor);
    @Invoker("getGravity")
    double arctic$getGravity();
}
