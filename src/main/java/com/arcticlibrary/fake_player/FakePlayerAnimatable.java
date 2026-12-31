//Human Made, AI Edited (0 created, 1 deleted, 5 modified)
package com.arcticlibrary.fake_player;

import com.arcticlibrary.vehicle.VehicleEntity;
import net.minecraft.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.*;

public class FakePlayerAnimatable implements GeoAnimatable {
    private final AnimatableInstanceCache CACHE = GeckoLibUtil.createInstanceCache(this);
    private final LivingEntity reference;
    private final List<AnimationController<FakePlayerAnimatable>> extraControllers;

    FakePlayerAnimatable(LivingEntity reference, List<AnimationController<FakePlayerAnimatable>> extraControllers) {
        this.reference = reference;
        this.extraControllers = extraControllers;
    }

    public static FakePlayerAnimatable createAnimatable(@NotNull LivingEntity rider) {
        return new FakePlayerAnimatable(rider, List.of());
    }
    public static FakePlayerAnimatable createAnimatable(@NotNull LivingEntity rider, List<AnimationController<FakePlayerAnimatable>> extraControllers) {
        return new FakePlayerAnimatable(rider, extraControllers);
    }


    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        for (AnimationController<FakePlayerAnimatable> controller : extraControllers) controllers.add(controller);
        controllers.add(new AnimationController<>(this, "sit", 5, state->{
            if (reference.getRootVehicle() instanceof VehicleEntity ve && ve.getDefaultAnimation(reference) != null && ve.getSeatUsers().stream().anyMatch(e->e.getUuid().equals(reference.getUuid())))
                return state.setAndContinue(ve.getDefaultAnimation(reference));
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return CACHE;
    }

    @Override
    public double getTick(Object object) {
        return reference.age;
    }

    public LivingEntity getReference() {
        return reference;
    }

    /** If false the vehicle has no animation for its rider. */
    public boolean isAnimated() {
        return !extraControllers.isEmpty() || (reference.getRootVehicle() instanceof VehicleEntity ve && ve.getDefaultAnimation(reference) != null);
    }
}
