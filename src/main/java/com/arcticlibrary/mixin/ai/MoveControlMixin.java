//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.mixin.ai;

import com.arcticlibrary.entity.RestrainableEntity;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MoveControl.class)
public class MoveControlMixin {

    @Inject(method = "tick",at=@At("HEAD"), cancellable = true)
    private void tick(CallbackInfo ci) {
        MoveControl moveControl = (MoveControl)(Object)this;
        MobEntity entity = ((MoveControlAccessor)moveControl).arctic$getEntity();
        if (entity instanceof RestrainableEntity e && !e.canMove()) {
            entity.setForwardSpeed(0.0F);
            ci.cancel();
        }
    }
}
