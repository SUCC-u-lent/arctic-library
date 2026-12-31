//Human Made, AI Edited (6 created, 0 deleted, 2 modified)
package com.arcticlibrary.fake_player;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.util.Identifier;
import com.arcticlibrary.vehicle.VehicleEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.*;

import java.util.List;

/** Defines its riders to be replaced with a geo-model that can be animated. Works for players and every mob with a player-like model, others are only attached to the seat, see {@link FakePlayerPose#canPose}. */
public interface FakeablePlayerConnector {
    Identifier DEFAULT_ANIMATIONS = ArcticLibrary.id("animations/fake_player.animation.json");

    /** The file that the animations of its riders are in. Override it to add your own. */
    default Identifier getFakePlayerAnimations() { return DEFAULT_ANIMATIONS; }
    default boolean hideRider(LivingEntity rider) { return true; }
    default List<LivingEntity> getRidersToFake() {
        List<Entity> passengers = ((Entity)this).getPassengerList();
        if (((Entity)this) instanceof VehicleEntity ve) passengers = ve.getSeatUsers();
        return passengers
            .stream()
            .filter(LivingEntity.class::isInstance)
            .map(LivingEntity.class::cast)
            .toList();
    }
    default List<AnimationController<FakePlayerAnimatable>> registerFakePlayerControllers(LivingEntity rider) { return List.of(); }
    default boolean applyRideOffset(FakePlayerAnimatable player) { return true; }
    default void applyModelOffset(FakePlayerAnimatable player, MatrixStack poseStack) {}
}
