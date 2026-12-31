//Human Made, AI Edited (0 created, 2 deleted, 2 modified)
package com.arcticlibrary.fake_player;

import net.minecraft.client.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

public class FakePlayerGeoRenderer extends GeoObjectRenderer<FakePlayerAnimatable> {
    public FakePlayerGeoRenderer() {
        super(new FakePlayerModel());
    }

    @Override
    public void preRender(MatrixStack poseStack, FakePlayerAnimatable animatable, BakedGeoModel model, @Nullable VertexConsumerProvider bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {

    }

    /**
     * Draws the rider with its real renderer, posed by the fake player's animations.
     *
     * @param vehicleRotation rotation of the pose stack at the vehicle's origin
     */
    public void renderPlayer(MatrixStack poseStack, FakePlayerAnimatable animatable, VertexConsumerProvider bufferSource, Quaternionf vehicleRotation, float partialTick) {
        LivingEntity rider = animatable.getReference();
        EntityRenderDispatcher dispatcher = MinecraftClient.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super LivingEntity> renderer = dispatcher.getRenderer(rider);

        BakedGeoModel model = animatable.isAnimated() && FakePlayerPose.canPose(rider) ? animate(animatable, partialTick) : null;
        Quaternionf seatRotation = poseStack.peek().getPositionMatrix().getNormalizedRotation(new Quaternionf());

        FakePlayerPose pose = new FakePlayerPose(rider, model, vehicleRotation, seatRotation, partialTick);
        FakePlayerPose.setCurrent(pose);
        try {
            renderer.render(rider, rider.getYaw(partialTick), partialTick, poseStack, bufferSource, dispatcher.getLight(rider, partialTick));
        } finally {
            FakePlayerPose.setCurrent(null);
            pose.reset();
        }
    }

    /** Updates the bones to the current frame of the animation, without drawing them. */
    private BakedGeoModel animate(FakePlayerAnimatable animatable, float partialTick) {
        GeoModel<FakePlayerAnimatable> geoModel = this.getGeoModel();
        BakedGeoModel model = geoModel.getBakedModel(geoModel.getModelResource(animatable, this));
        AnimationState<FakePlayerAnimatable> state = new AnimationState<>(animatable, 0, 0, partialTick, false);
        // GeckoLib only adds the partial tick by itself for entities, without it the animation runs at 20 fps.
        state.setData(DataTickets.TICK, animatable.getTick(animatable) + partialTick);
        geoModel.handleAnimations(animatable, this.getInstanceId(animatable), state, partialTick);
        return model;
    }
}
