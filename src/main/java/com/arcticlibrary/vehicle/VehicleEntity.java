//Human Made, AI Edited (38 created, 0 deleted, 8 modified)
package com.arcticlibrary.vehicle;

import com.arcticlibrary.model.GeoModelProvider;
import com.arcticlibrary.fake_player.FakePlayerAnimations;
import com.arcticlibrary.mixin.entity.EntityInvoker;
import com.arcticlibrary.model.GlobalGeoBone;
import net.minecraft.entity.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Arm;
import net.minecraft.util.math.*;
import org.joml.*;
import org.joml.Math;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.*;

public interface VehicleEntity {
    enum NonPassengerMode {
        VANILLA {
            @Override
            public Vec3d getPos(Entity passenger, VehicleEntity vehicleEntity) {
                var entity = (LivingEntity & VehicleEntity & GeoModelProvider) vehicleEntity;
                return entity.getPos().add(((EntityInvoker)entity).arctic$getPassengerAttachmentPos(passenger, entity.getDimensions(entity.getPose()), entity.getScale() * entity.getScaleFactor()));
            }
        },
        HELD {
            @Override
            public Vec3d getPos(Entity passenger, VehicleEntity vehicleEntity) {
                var entity = (Entity & VehicleEntity & GeoModelProvider) vehicleEntity;
                int passengerIndex = entity.getPassengerList().indexOf(passenger);
                if (passengerIndex == -1) passengerIndex = 0;
                passengerIndex %= 2;
                GlobalGeoBone box = entity.getArmItemAnchorBounds(passengerIndex == 0 ? Arm.RIGHT : Arm.LEFT, false);
                if (box == null) return entity.getPos();
                Matrix4f bottomPos = box.globalPivot();
                Vector3f trans = bottomPos.getTranslation(new Vector3f());
                float passengerHeight = passenger.getHeight() / 1.25f;
                return entity.getPos()
                        .add(trans.x, trans.y, trans.z)
                        .subtract(0,passengerHeight,0);
            }
        };

        public abstract Vec3d getPos(Entity passenger, VehicleEntity vehicleEntity);
    }
    /** A list of passengers that are affected by the seat system, else they are attached based on {@link NonPassengerMode}. */
    default List<Entity> getSeatUsers() { return ((Entity)this).getPassengerList(); }
    default NonPassengerMode getNonSeatUserMode() { return NonPassengerMode.HELD; }
    default RawAnimation getDefaultAnimation() { return FakePlayerAnimations.SIT; }
    /** Override this one if it depends on the seat. With null they stand normally. */
    default RawAnimation getDefaultAnimation(Entity passenger) { return this.getDefaultAnimation(); }
    default float getCameraDistanceMultiplier() { return 0.5f; }
    default Vec3d getCameraOffset(Entity entity) { return Vec3d.ZERO; }
    default Vec3d getCameraOffset(Entity entity, float tickDelta) { return this.getCameraOffset(entity); }
    default int getSeatCount() { return 12; }
    /** Owner seat if -1 can be any seat */
    default int getOwnerSeat() { return -1; }
    /** The seat that goes to its mouth when it eats someone. */
    default int getEatingSeat() { return getOwnerSeat(); }
    default int[] getSeatFillOrder() { return new int[] {1,2,3,4,5,6,7,8,9,10,12,11}; }
    default boolean acceptOnlyOwner() { return false; }
    default boolean acceptOnlyOwnerControl() { return false; }
    default boolean overrideAllPassengerCameras() { return false; }
    default boolean forceCameraToFakeModel() { return false; }
    /** If pressing jump makes it jump while it isn't flying. How high is up to its {@link net.minecraft.entity.attribute.EntityAttributes#GENERIC_JUMP_STRENGTH}. */
    default boolean canJumpWhileRidden() { return true; }
    /** If the rider can steer it up and down in water, with jump and sneak. Without this it just slowly sinks. */
    default boolean canSwimWhileRidden() { return false; }
    /** How much faster it is in water than on land. */
    default float getSwimmingMultiplier() { return 1; }
    /** How deep it has to be in the water to swim, compared to its height. It floats at this height, in less deep water it walks on the ground. */
    default float getSwimmingDepth() { return 0.4f; }
    /** How much deeper it is than it has to be to swim, in blocks. Negative if it isn't deep enough. */
    default double getDepthLeft() {
        Entity entity = (Entity)this;
        return entity.getFluidHeight(FluidTags.WATER) - entity.getHeight() * this.getSwimmingDepth();
    }
    /** How much faster it flies while the rider is sprinting. */
    default float getFlyingSprintMultiplier() { return 1.5f; }
    /** How much faster it walks while the rider is sprinting. */
    default float getWalkingSprintMultiplier() { return 1.5f; }
    default Map<UUID, Integer> getPassengerSeatOverrides() {return new HashMap<>();}
    default void writeVehicleNbt(NbtCompound nbt) {
        Map<UUID, Integer> map = getPassengerSeatOverrides();
        if (map.isEmpty()) return;
        NbtCompound compound = new NbtCompound();
        map.forEach((uuid, seatNumber)-> compound.putInt("entity_"+uuid.getLeastSignificantBits()+":"+uuid.getMostSignificantBits(), seatNumber));
        nbt.put("seatNumbers", compound);
    }
    default Map<UUID, Integer> readVehicleNbt(NbtCompound nbt) {
        if (!nbt.contains("seatNumbers")) return new HashMap<>();
        HashMap<UUID, Integer> map = new HashMap<>();
        NbtCompound compound = nbt.getCompound("seatNumbers");
        compound.getKeys().forEach(key->{
            try{
                String data = key.split("_")[1];
                String[] bits = data.split(":");
                UUID uuid = new UUID(Long.parseLong(bits[0]), Long.parseLong(bits[1]));
                int value = compound.getInt(key);
                map.put(uuid,value);
            }catch (Exception ignored) {}
        });
        return map;
    }
    default int getSeatNumber(Entity passenger) {
        if (passenger == null) return 0;
        Map<UUID, Integer> seatPositions = getPassengerSeatOverrides();
        if (seatPositions.containsKey(passenger.getUuid())) return seatPositions.get(passenger.getUuid());
        Entity entity = (Entity)this;
        UUID ownerUuid = this instanceof Tameable t ? t.getOwnerUuid() : null;
        if (ownerUuid != null && ownerUuid.equals(passenger.getUuid()) && getOwnerSeat() != -1) return getOwnerSeat();
        int rank = 0;
        for (Entity other : this.getSeatUsers()) {
            if (other == passenger) break;
            if (!other.getUuid().equals(ownerUuid)) rank++;
        }
        int[] seatFillOrder = getSeatFillOrder();
        int seatCount = getSeatCount();
        return seatFillOrder[Math.min(rank, seatCount - 1)];
    }
    default void setPassengerSeat(Entity passenger, int seatNumber) {
        Map<UUID, Integer> map = this.getPassengerSeatOverrides();
        map.put(passenger.getUuid(), seatNumber);
        if (!passenger.getWorld().isClient) new PassengerSeatPacket(((Entity)this).getId(), passenger.getUuid(), seatNumber).sendToTracking((Entity)this);
    }
    default void resetPassengerSeat(Entity passenger) {
        Map<UUID, Integer> map = this.getPassengerSeatOverrides();
        if (!map.containsKey(passenger.getUuid())) return;
        map.remove(passenger.getUuid());
        if (!passenger.getWorld().isClient) new PassengerSeatPacket(((Entity)this).getId(), passenger.getUuid(), PassengerSeatPacket.NORMAL_SEAT).sendToTracking((Entity)this);
    }
    // region Control
    /**
     * Who steers is normally decided by who owns it. This overrides that, until they get off again.
     * True if they should steer even if they don't own it, false if they're only being carried.
     */
    default void setPassengerControl(Entity passenger, boolean canControl) {
        this.getPassengerControls().put(passenger.getUuid(), canControl);
        if (!passenger.getWorld().isClient) new PassengerControlPacket(((Entity)this).getId(), passenger.getUuid(), Optional.of(canControl)).sendToTracking((Entity)this);
    }
    default void resetPassengerControl(Entity passenger) {
        if (this.getPassengerControls().remove(passenger.getUuid()) == null) return;
        if (!passenger.getWorld().isClient) new PassengerControlPacket(((Entity)this).getId(), passenger.getUuid(), Optional.empty()).sendToTracking((Entity)this);
    }
    default boolean isGivenControl(Entity passenger) { return passenger != null && Boolean.TRUE.equals(this.getPassengerControls().get(passenger.getUuid())); }
    default boolean isDeniedControl(Entity passenger) { return passenger != null && Boolean.FALSE.equals(this.getPassengerControls().get(passenger.getUuid())); }
    default Map<UUID, Boolean> getPassengerControls() {
        return this instanceof PassengerControlHolder holder ? holder.arctic$getPassengerControls() : new HashMap<>();
    }
    // endregion
    default String getSeatBoneName(Entity passenger) {
        int seat = getSeatNumber(passenger);
        return seat == 1 ? "passenger_seat" : "passenger_seat" + seat;
    }
    default Vec3d getSeatOffset(Entity passenger) {
        return new Vec3d(0, passenger.getBoundingBox().getLengthY() / 2, 0);
    }
    /** If true the rider doesn't tilt with the bone of its seat. For seats on hands, else a raised arm lays the rider down inside of it. */
    default boolean keepsRiderUpright(Entity passenger) { return false; }
    default boolean isAnySeatTaken(int... seats) {
        Entity entity = (Entity)this;
        for (Entity passenger : this.getSeatUsers()) {
            int seat = getSeatNumber(passenger);
            for (int s : seats) if (s == seat) return true;
        }
        return false;
    }
    /**
     * Gets the seat position of the passenger, basically to use this do
     * <pre><code> @Override public Vec3d getPassengerRidingPos(Entity passenger) { return this.getPassengerSeatPosition(passenger); } </code></pre>
     */
    default Vec3d getPassengerSeatPosition(Entity passenger) {
        var entity = (LivingEntity & GeoModelProvider) this;
        if (this.getSeatUsers().stream().noneMatch(e->e.getUuid().equals(passenger.getUuid())))
            return this.getNonSeatUserMode().getPos(passenger,this);
        GlobalGeoBone globalBone = entity.getGlobalBone(getSeatBoneName(passenger), false);
        if (globalBone == null) return entity.getPos().add(((EntityInvoker) entity).arctic$getPassengerAttachmentPos(passenger, entity.getDimensions(entity.getPose()), entity.getScale() * entity.getScaleFactor()));

        // Seat pivot
        Vector3f seatPos = globalBone.globalPivot().getTranslation(new Vector3f());

        // Rider's own yaw decides facing (same as the render code)
        Quaternionf facing = RotationAxis.POSITIVE_Y.rotationDegrees(180f - passenger.getYaw());

        // Pitch from where the bone points (no euler angles, no gimbal lock)
        Vector3f forward = globalBone.globalRotation().transform(new Vector3f(0f, 0f, 1f));
        float horizontal = (float) Math.sqrt(forward.x * forward.x + forward.z * forward.z);
        float pitch = this.keepsRiderUpright(passenger) ? 0 : (float) Math.atan2(-forward.y, horizontal);
        Quaternionf pitchRot = RotationAxis.POSITIVE_X.rotation(pitch);

        // Seat offset: into facing space, then pitch, then back out by facing
        Vec3d seatOffset = getSeatOffset(passenger);
        Vector3f offset = facing.conjugate(new Quaternionf())
                .transform(new Vector3f((float) seatOffset.x, (float) seatOffset.y, (float) seatOffset.z));
        pitchRot.transform(offset);
        facing.transform(offset);

        return entity.getPos().add(seatPos.x + offset.x, seatPos.y + offset.y, seatPos.z + offset.z);
    }
}
