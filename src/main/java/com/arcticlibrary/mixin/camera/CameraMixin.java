//Human Made, AI Edited (12 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.camera;

import com.llamalad7.mixinextras.sugar.Local;
import com.arcticlibrary.camera.CameraOverrideClient;
import com.arcticlibrary.model.GeoModelProvider;
import com.arcticlibrary.vehicle.VehicleEntity;
import com.arcticlibrary.fake_player.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private Entity focusedEntity;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    private float cameraY;

    @Shadow
    private float lastCameraY;

    @Shadow
    public abstract Entity getFocusedEntity();

    @Unique
    private Entity getCameraFocus() {
        Entity focusEntity = this.focusedEntity;
        Entity rootVehicle = focusEntity.getRootVehicle();
        if (isChangedCameraFocus()) return rootVehicle;
        return focusEntity;
    }
    @Unique
    private boolean isChangedCameraFocus() {
        MinecraftClient client = MinecraftClient.getInstance();
        Perspective perspective = client == null ? Perspective.FIRST_PERSON : client.options.getPerspective();
        if (perspective.isFirstPerson()) return false;
        Entity focusEntity = this.focusedEntity;
        Entity rootVehicle = focusEntity.getRootVehicle();
        return rootVehicle instanceof VehicleEntity v && ((rootVehicle.getControllingPassenger() != null && rootVehicle.getControllingPassenger().getUuid().equals(focusEntity.getUuid())) || v.overrideAllPassengerCameras());
    }

    @Unique
    private static final double HEIGHT_SMOOTHING = 8; // Higher follows the seat's height faster.
    @Unique
    private double riderHeight;
    @Unique
    private int riderHeightVehicle = -1;
    @Unique
    private long riderHeightTime;

    /** How high the rider is above the vehicle. Smoothed, as the seat bobs up and down with the vehicle's animations. */
    @Unique
    private double getSmoothRiderHeight(Entity vehicle, double height) {
        long now = System.nanoTime();
        double seconds = (now - this.riderHeightTime) / 1.0e9;
        this.riderHeightTime = now;
        // Just got on, switched to third person, or the game was frozen.
        if (this.riderHeightVehicle != vehicle.getId() || seconds > 0.5) this.riderHeight = height;
        else this.riderHeight = MathHelper.lerp(1 - Math.exp(-HEIGHT_SMOOTHING * seconds), this.riderHeight, height);
        this.riderHeightVehicle = vehicle.getId();
        return this.riderHeight;
    }

    @Redirect(method = "update", at= @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setPos(DDD)V", ordinal = 0))
    private void updateSetPos1(Camera instance, double x, double y, double z, @Local(argsOnly = true) float tickDelta) {
        Entity focusedEntity = getCameraFocus();
        Vec3d cameraOffset = this.focusedEntity.getRootVehicle() != null && this.focusedEntity.getRootVehicle() instanceof VehicleEntity v ? v.getCameraOffset(this.focusedEntity, tickDelta) : Vec3d.ZERO;
        Vec3d baseOffset = new Vec3d(x,y,z)
                .add(cameraOffset);

        boolean focusFakePlayer = this.focusedEntity.getRootVehicle() != null && this.focusedEntity.getRootVehicle() instanceof VehicleEntity v && v.forceCameraToFakeModel();
        if (!isChangedCameraFocus() && !focusFakePlayer) {
            this.setPos(baseOffset.x, baseOffset.y, baseOffset.z);
            return;
        }

        if (focusFakePlayer && this.focusedEntity instanceof PlayerEntity player) {
            var rootVehicle = (Entity & VehicleEntity & GeoModelProvider & FakeablePlayerConnector) player.getRootVehicle();
            MatrixStack poseStack = new MatrixStack();
            poseStack.push();
            FakePlayerAnimatable fakePlayerAnimatable = FakePlayerAnimatable.createAnimatable(player);

            String seatBone = rootVehicle.getSeatBoneName(player);
            if (seatBone != null && FakePlayerRenderLayer.attachToSeat(poseStack, rootVehicle, rootVehicle.getModel(), player, seatBone, tickDelta)) {
                // Attached to the animated bone, nothing else to do.
            } else if (rootVehicle.applyRideOffset(fakePlayerAnimatable)) {
                // Fallback for entities with no seat bone: follow the real player's position.
                Vec3d realPlayerPos = player.getLerpedPos(tickDelta);
                Vec3d difference = realPlayerPos.subtract(rootVehicle.getLerpedPos(tickDelta));
                poseStack.translate(difference.x,difference.y,difference.z);
                poseStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-player.getYaw() + 180));
            }
            rootVehicle.applyModelOffset(fakePlayerAnimatable, poseStack);

            Vector3f position = poseStack.peek().getPositionMatrix().getTranslation(new Vector3f());
            poseStack.pop();

            Vec3d vehiclePos = rootVehicle.getLerpedPos(tickDelta)
                    .add(cameraOffset);
            this.setPos(
                    vehiclePos.x + position.x(),
                    vehiclePos.y + position.y() + MathHelper.lerp(tickDelta, this.lastCameraY, this.cameraY),
                    vehiclePos.z + position.z()
            );
            return;
        }

        // Centered on the vehicle, at the rider's eye height (y already has that included).
        // The offset is added afterwards, else it would get subtracted again with the rider's height.
        Vec3d vehiclePos = focusedEntity.getLerpedPos(tickDelta);
        Vec3d cameraPos = vehiclePos
                .add(0, getSmoothRiderHeight(focusedEntity, y - vehiclePos.y), 0)
                .add(cameraOffset);
        this.setPos(cameraPos.x, cameraPos.y, cameraPos.z);
    }

    @Redirect(method = "update", at= @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getScale()F"))
    private float updategetScale(LivingEntity instance) {
        if (getCameraFocus() instanceof LivingEntity le) return le.getScale();
        return instance.getScale();
    }
    @Redirect(method = "clipToSpace", at= @At(value = "NEW", target = "(Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/world/RaycastContext$ShapeType;Lnet/minecraft/world/RaycastContext$FluidHandling;Lnet/minecraft/entity/Entity;)Lnet/minecraft/world/RaycastContext;"))
    private RaycastContext updateclipToSpace(Vec3d start, Vec3d end, RaycastContext.ShapeType shapeType, RaycastContext.FluidHandling fluidHandling, Entity entity) {
        Entity cameraFocus = getCameraFocus();
        return new RaycastContext(start,end, shapeType, fluidHandling, cameraFocus);
    }
    @ModifyArg(method = "update", at= @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;clipToSpace(F)F"))
    private float updateClipDistance(float f) {
        Entity cameraFocus = getCameraFocus();
        float clipDistance = 1;
        if (cameraFocus instanceof VehicleEntity ve) clipDistance = MathHelper.clamp(ve.getCameraDistanceMultiplier(),0.1f,1);
        return f * clipDistance;
    }

    @Redirect(method = "update", at= @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 0))
    private void updateSetRotation1(Camera instance, float yaw, float pitch, @Local(argsOnly = true) float tickDelta) {
        Entity cameraFocus = getCameraFocus();
        // The vehicle only pitches half as far as its rider, the camera has to look where the rider is aiming.
        if (cameraFocus.getControllingPassenger() == this.focusedEntity) {
            this.setRotation(yaw, pitch);
            return;
        }
        this.setRotation(cameraFocus.getYaw(tickDelta), cameraFocus.getPitch(tickDelta));
    }
    @Redirect(method = "update", at= @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 2))
    private void updateSetRotation2(Camera instance, float yaw, float pitch) {
        Entity cameraFocus = getCameraFocus();
        if ( cameraFocus instanceof LivingEntity) {
            Direction direction = ((LivingEntity)cameraFocus).getSleepingDirection();
            this.setRotation(direction != null ? direction.asRotation() - 180.0F : 0.0F, 0.0F);
        }
        this.setRotation(yaw,pitch);
    }

    /** See {@link com.arcticlibrary.camera.CameraOverride}. */
    @Inject(method = "update", at= @At("TAIL"))
    private void updateCameraOverride(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        CameraOverrideClient.View view = CameraOverrideClient.getView(tickDelta);
        if (view == null) return;
        this.setRotation(view.yaw(), view.pitch());
        this.setPos(view.position().x, view.position().y, view.position().z);
    }
}
