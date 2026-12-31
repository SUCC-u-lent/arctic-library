//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.mixin.ai;

import com.arcticlibrary.entity.RestrainableEntity;
import net.minecraft.entity.ai.control.*;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LookControl.class)
public class LookControlMixin {

    @Inject(method = "tick",at=@At("HEAD"), cancellable = true)
    private void tick(CallbackInfo ci) {
        LookControl lookControl = (LookControl)(Object)this;
        MobEntity entity = ((LookControlAccessor)lookControl).arctic$getEntity();
        if (entity instanceof RestrainableEntity e && !e.canLook()) ci.cancel();
    }
}
