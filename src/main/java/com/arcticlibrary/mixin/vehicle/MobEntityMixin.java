//Human Made, AI Edited (52 created, 2 deleted, 18 modified)
package com.arcticlibrary.mixin.vehicle;

import com.arcticlibrary.mixin.entity.LivingEntityAccessor;
import com.arcticlibrary.entity.FlyingEntity;
import com.arcticlibrary.entity.SittableEntity;
import com.arcticlibrary.vehicle.*;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin extends LivingEntity implements PassengerControlHolder {
    @Unique private Map<UUID, Boolean> arctic$passengerControls;

    @Override public Map<UUID, Boolean> arctic$getPassengerControls() {
        if (this.arctic$passengerControls == null) this.arctic$passengerControls = new HashMap<>(); // Can be needed before the constructor is done.
        return this.arctic$passengerControls;
    }

    public MobEntityMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "interactMob",at=@At("HEAD"), cancellable = true)
    private void interact(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        MobEntity base = (MobEntity) (Object) this;
        if (!(base instanceof Tameable) || !(base instanceof VehicleEntity)) return;
        var entity = (MobEntity & Tameable & VehicleEntity) base;
        boolean allowRider = !entity.acceptOnlyOwner() || (entity.getOwnerUuid() != null && entity.getOwnerUuid().equals(player.getUuid()));
        if (!this.hasPassengers() && !this.isBaby() && allowRider && entity.getOwnerUuid() != null && !player.shouldCancelInteraction()) {
            player.setYaw(entity.getYaw());
            player.setPitch(entity.getPitch());
            player.startRiding(entity, true);
            cir.setReturnValue(ActionResult.success(entity.getWorld().isClient));
        }
    }

    /** It only lasts for one ride. The client gets told by the server, there it also gets called when someone else gets on. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.getWorld().isClient && (Object) this instanceof VehicleEntity vehicle) vehicle.resetPassengerControl(passenger);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        if ((Object) this instanceof VehicleEntity vehicle)
            vehicle.getPassengerControls().forEach((uuid, canControl)->new PassengerControlPacket(this.getId(), uuid, Optional.of(canControl)).send(player));
    }

    /** Without this the rider can't start sprinting. */
    @Override
    public boolean canSprintAsVehicle() {
        return (Object) this instanceof VehicleEntity || super.canSprintAsVehicle();
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity controllingPlayer, Vec3d movementInput) {
        if (!((Object) this instanceof VehicleEntity)) return super.getControlledMovementInput(controllingPlayer, movementInput); // Leave everything else alone.
        // Creative style flight: jump = up, sneak = down. Only while the mob is in its flying state.
        double vertical = 0;
        if (((Object) this instanceof FlyingEntity flyer && flyer.isFlying()) || this.arctic$isSwimmingRidden()) {
            vertical = (((LivingEntityAccessor)controllingPlayer).arctic$isJumping() ? 1 : 0) - (controllingPlayer.isSneaking() ? 1 : 0);
        }
        if ((Object) this instanceof SittableEntity sittable && sittable.isSitting())
            return Vec3d.ZERO;
        return new Vec3d(
                controllingPlayer.sidewaysSpeed * 0.5F,
                vertical,
                controllingPlayer.forwardSpeed
        );
    }

    @Inject(method = "getControllingPassenger",at=@At("HEAD"),cancellable = true)
    public void getControllingPassenger(CallbackInfoReturnable<LivingEntity> cir) {
        MobEntity base = (MobEntity) (Object) this;
        if (!(base instanceof VehicleEntity vehicle)) return;
        for (Entity passenger : this.getPassengerList()) {
            if (!(passenger instanceof LivingEntity living) || !vehicle.isGivenControl(living)) continue;
            cir.setReturnValue(living);
            return;
        }
        if (!(base instanceof Tameable tameable) || tameable.getOwnerUuid() == null) {
            if (vehicle.isDeniedControl(this.getFirstPassenger())) cir.setReturnValue(null); // Vanilla lets the first one steer.
            return;
        }
        var entity = (MobEntity & Tameable & VehicleEntity) base;
        boolean acceptAnyControl = !entity.acceptOnlyOwnerControl();
        LivingEntity controllingPassenger = entity.getSeatUsers()
                .stream()
                .filter(LivingEntity.class::isInstance)
                .map(LivingEntity.class::cast)
                .filter(e->entity.getOwnerUuid().equals(e.getUuid()) && !entity.isDeniedControl(e))
                .findFirst()
                .orElse(null);
        if (acceptAnyControl && controllingPassenger == null) controllingPassenger = entity.getSeatUsers()
                .stream()
                .filter(LivingEntity.class::isInstance)
                .map(LivingEntity.class::cast)
                .filter(e->!entity.isDeniedControl(e))
                .findFirst()
                .orElse(null);
        cir.setReturnValue(controllingPassenger);
    }

    @Override
    protected void tickControlled(PlayerEntity controllingPlayer, Vec3d movementInput) {
        if ((Object) this instanceof SittableEntity sittable && sittable.isSitting()) movementInput = Vec3d.ZERO;
        super.tickControlled(controllingPlayer, movementInput);
        MobEntity base = (MobEntity) (Object) this;
        if (!(base instanceof VehicleEntity vehicle)) return;
        Vec2f vec2f = this.getControlledRotation(controllingPlayer);
        this.setRotation(vec2f.y, vec2f.x);
        this.prevYaw = this.bodyYaw = this.headYaw = this.getYaw();
        // Not updated while riding, so walking into the mob before getting on would keep cancelling the sprint.
        controllingPlayer.horizontalCollision = false;
        if (this.isSprinting() != controllingPlayer.isSprinting()) this.setSprinting(controllingPlayer.isSprinting());

        boolean isFlyer = base instanceof FlyingEntity;
        boolean flying = isFlyer && ((FlyingEntity) base).isFlying();
        if (isFlyer) this.setNoGravity(flying); // No gravity while flying, normal gravity once walking.

        boolean swimming = !flying && this.arctic$isSwimmingRidden();

        // Sprinting only changes the movement speed attribute by itself, not the flying speed.
        double speed = !flying
                ? base.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) * (this.isSprinting() ? vehicle.getWalkingSprintMultiplier() : 1)
                : base.getAttributeValue(EntityAttributes.GENERIC_FLYING_SPEED) * (this.isSprinting() ? vehicle.getFlyingSprintMultiplier() : 1);

        Vec3d velocity = movementInput
                .rotateY((float) Math.toRadians(-this.getYaw()))
                .multiply(speed);
        if (swimming) {
            velocity = velocity.multiply(vehicle.getSwimmingMultiplier());
            // Stops at the surface instead of jumping out of it, and sinks until it's deep enough. Except at a shore, so it can get back on land.
            boolean climbing = velocity.y > 0 && this.horizontalCollision;
            velocity = new Vec3d(velocity.x, climbing ? Math.max(velocity.y, arctic$CLIMB_SPEED) : Math.min(velocity.y, Math.max(vehicle.getDepthLeft(), -arctic$SINK_SPEED)), velocity.z);
        }
        // Walking mode: keep vertical velocity so gravity and jumping still work.
        else if (!flying) velocity = new Vec3d(velocity.x, this.getVelocity().y, velocity.z);
        this.setVelocity(velocity);

        boolean wantsToJump = ((LivingEntityAccessor) controllingPlayer).arctic$isJumping();
        if (!flying && !swimming && wantsToJump && this.isOnGround() && vehicle.canJumpWhileRidden()) this.jump();
    }
    @Unique private static final double arctic$CLIMB_SPEED = 0.42; // Enough to get up one block after leaving the water.
    @Unique private static final double arctic$SINK_SPEED = 0.2;
    @Unique
    private boolean arctic$isSwimmingRidden() {
        if (!((Object) this instanceof VehicleEntity vehicle) || !vehicle.canSwimWhileRidden() || !this.isTouchingWater()) return false;
        if (vehicle.getDepthLeft() >= 0) return true;
        // Not deep enough, so it walks if it's on the ground. Going up means it's jumping or climbing out.
        if (!this.isOnGround() && this.getVelocity().y <= 0.05) return true;
        return this.horizontalCollision && this.getControllingPassenger() instanceof PlayerEntity rider && ((LivingEntityAccessor) rider).arctic$isJumping();
    }
    @Unique
    protected Vec2f getControlledRotation(LivingEntity controllingPassenger) {
        return new Vec2f(controllingPassenger.getPitch() * 0.5F, controllingPassenger.getYaw());
    }
}
