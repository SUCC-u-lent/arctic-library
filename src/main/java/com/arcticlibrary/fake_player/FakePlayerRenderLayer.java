//Human Made, AI Edited (0 created, 1 deleted, 4 modified)
package com.arcticlibrary.fake_player;

import com.arcticlibrary.vehicle.VehicleEntity;
import com.arcticlibrary.wall_walking.WallTilt;
import com.arcticlibrary.model.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.math.*;
import org.jetbrains.annotations.Nullable;
import org.joml.*;
import org.joml.Math;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.*;

public class FakePlayerRenderLayer<E extends GeoAnimatable & FakeablePlayerConnector & VehicleEntity> extends GeoRenderLayer<E> {
    private final FakePlayerGeoRenderer playerRenderer = new FakePlayerGeoRenderer();
    private final HashMap<UUID,FakePlayerAnimatable> CACHED_ANIMATABLES = new HashMap<>();

    public FakePlayerRenderLayer(GeoRenderer<E> entityRendererIn) {
        super(entityRendererIn);
    }
    @Override
    public void render(MatrixStack poseStack, E animatable, BakedGeoModel bakedModel, @Nullable RenderLayer renderType, VertexConsumerProvider bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        Entity vehicle = (Entity) animatable;
        Vec3d entityPos = vehicle.getLerpedPos(partialTick);
        Quaternionf vehicleRotation = poseStack.peek().getPositionMatrix().getNormalizedRotation(new Quaternionf());

        // Shared by every vehicle using this renderer, so don't touch the riders of the others.
        CACHED_ANIMATABLES.values().removeIf(r->r.getReference() == null || r.getReference().isRemoved() || !r.getReference().hasVehicle());

        for (LivingEntity rider : animatable.getRidersToFake()) {
            if (!FakePlayerPose.canAttach(rider)) continue;
            if (rider == client.getCameraEntity() && client.options.getPerspective().isFirstPerson()) continue;

            FakePlayerAnimatable player = CACHED_ANIMATABLES.computeIfAbsent(
                    rider.getUuid(),
                    uuid -> FakePlayerAnimatable.createAnimatable(
                            rider,
                            animatable.registerFakePlayerControllers(rider)
                    )
            );

            poseStack.push();

            String seatBone = animatable.getSeatBoneName(rider);
            if (seatBone != null && attachToSeat(poseStack, animatable, bakedModel, rider, seatBone, partialTick)) {
                // Attached to the animated bone, nothing else to do.
            } else if (animatable.applyRideOffset(player)) {
                // Fallback for entities with no seat bone: follow the real player's position.
                Vec3d realPlayerPos = rider.getLerpedPos(partialTick);
                Vec3d difference = realPlayerPos.subtract(entityPos);
                poseStack.translate(difference.x,difference.y,difference.z);
                poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-rider.getYaw() + 180));
            }
            animatable.applyModelOffset(player,poseStack);

            playerRenderer.renderPlayer(poseStack, player, getRiderBuffers(client, vehicle, rider, bufferSource), vehicleRotation, partialTick);
            if (client.hasOutline(vehicle)) setOutlineColor(client, vehicle);

            poseStack.pop();
        }
    }

    /** The rider glows (or doesn't) by itself, no matter if the vehicle does. */
    private static VertexConsumerProvider getRiderBuffers(MinecraftClient client, Entity vehicle, LivingEntity rider, VertexConsumerProvider bufferSource) {
        if (client.hasOutline(rider)) return setOutlineColor(client, rider);
        return client.hasOutline(vehicle) ? client.getBufferBuilders().getEntityVertexConsumers() : bufferSource;
    }

    private static VertexConsumerProvider setOutlineColor(MinecraftClient client, Entity entity) {
        OutlineVertexConsumerProvider outlines = client.getBufferBuilders().getOutlineVertexConsumers();
        int color = entity.getTeamColorValue();
        outlines.setColor(ColorHelper.Argb.getRed(color), ColorHelper.Argb.getGreen(color), ColorHelper.Argb.getBlue(color), 255);
        return outlines;
    }

    /**
     * Moves the pose stack onto the rider's seat bone, using the bone's current animated state.
     * <p>
     * The stack the layer receives is only translated to the entity's origin (no entity scale, no body yaw),
     * so the seat position is worked out with the full scale + yaw chain, in world axes, same as getPassengerRidingPos.
     *
     * @return false if the bone couldn't be found (stack untouched).
     */
    public static <E extends GeoAnimatable & FakeablePlayerConnector & VehicleEntity> boolean attachToSeat(MatrixStack poseStack, E animatable, BakedGeoModel model, LivingEntity rider, String seatBoneName, float partialTick) {
        Optional<GeoBone> seat = model.getBone(seatBoneName);
        if (seat.isEmpty()) return false;
        Entity vehicle = (Entity) animatable;

        float bodyYaw = vehicle instanceof LivingEntity living
                ? MathHelper.lerpAngleDegrees(partialTick, living.prevBodyYaw, living.bodyYaw)
                : MathHelper.lerpAngleDegrees(partialTick, vehicle.prevYaw, vehicle.getYaw());
        GlobalGeoBone globalBone = GlobalGeoBone.of(bodyYaw, seat.get(), GeoModelUtils.getParentPath(model, seat.get()), vehicle, partialTick);
        Vector3f seatPos = globalBone
                .globalPivot()
                .getTranslation(new Vector3f());

        Vec3d feet = animatable.getSeatOffset(rider).subtract(rider.getVehicleAttachmentPos(vehicle));
        poseStack.translate(seatPos.x, seatPos.y, seatPos.z);
        WallTilt tilt = WallTilt.of(vehicle);
        if (tilt != null) poseStack.multiply(tilt.getRotation(partialTick));
        Quaternionf facing = RotationAxis.POSITIVE_Y.rotationDegrees(180f - bodyYaw);
        poseStack.multiply(facing);
        Quaternionf boneRot = GeoModelUtils.getModelSpaceRotation(model, seat.get());
        Vector3f forward = boneRot.transform(new Vector3f(0f, 0f, 1f));
        float horizontal = Math.sqrt(forward.x * forward.x + forward.z * forward.z);
        float pitch = (animatable.keepsRiderUpright(rider) ? 0 : Math.atan2(-forward.y, horizontal)) + seat.get().getRotX();
        poseStack.multiply(RotationAxis.POSITIVE_X.rotation(pitch));
        poseStack.multiply(RotationAxis.POSITIVE_Y.rotation(seat.get().getRotY()));
        poseStack.multiply(RotationAxis.POSITIVE_Z.rotation(seat.get().getRotZ()));

        Vector3f localFeet = facing.conjugate(new Quaternionf())
                .transform(new Vector3f((float) feet.x, (float) feet.y, (float) feet.z));
        poseStack.translate(localFeet.x, localFeet.y, localFeet.z);
        return true;
    }
}
