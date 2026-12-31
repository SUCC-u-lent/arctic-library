//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.animation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import software.bernie.geckolib.animation.AnimationController;

@Mixin(AnimationController.class)
public interface AnimationControllerAccessor {

    @Accessor("animationState")
    AnimationController.State arctic$getAnimationState();
    @Accessor("animationState")
    void arctic$setAnimationState(AnimationController.State state);
}
