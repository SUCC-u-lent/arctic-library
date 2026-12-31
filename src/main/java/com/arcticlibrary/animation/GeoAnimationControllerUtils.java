//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.animation;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.*;

@Deprecated(forRemoval = true)
public class GeoAnimationControllerUtils {
    public static <E extends GeoAnimatable> PlayState setAndContinueOnlyOnce(AnimationState<E> state, RawAnimation rawAnimation) {
        if (state.isCurrentAnimation(rawAnimation)) return PlayState.CONTINUE;
        return state.setAndContinue(rawAnimation);
    }
}
