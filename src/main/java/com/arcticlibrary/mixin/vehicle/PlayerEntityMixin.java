//Human Made, AI Edited (12 created, 18 deleted, 22 modified)
package com.arcticlibrary.mixin.vehicle;

import com.arcticlibrary.entity.DelayedDismount;
import com.arcticlibrary.entity.FlyingEntity;
import com.arcticlibrary.vehicle.VehicleEntity;
import com.arcticlibrary.wall_walking.WallWalker;
import com.arcticlibrary.vehicle.PlayerDismountState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.stat.Stat;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Shadow
    @Final
    private PlayerInventory inventory;

    @Shadow
    public abstract void increaseStat(Stat<?> stat, int amount);

    @Shadow
    public abstract void increaseStat(Identifier stat, int amount);

    @Unique private boolean arctic$wasSneaking;
    /** True when the current sneak press started while the vehicle was grounded (or not on a wall). */
    @Unique private boolean arctic$dismountArmed;
    /** Playing dismount animation, player will dismount when their entity.age hits this value. -1 if it isn't playing. */
    @Unique private int arctic$dismountAt = -1;

    @Unique private boolean arctic$canDismount(boolean existingReturnValue) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!PlayerDismountState.isDismountAllowed(player.getUuid())) {
            return false;
        }

        boolean sneaking = player.isSneaking();
        boolean justPressed = sneaking && !arctic$wasSneaking;
        arctic$wasSneaking = sneaking;

        Entity vehicle = player.getVehicle();
        if (vehicle instanceof WallWalker && vehicle instanceof LivingEntity climber) {
            // Sneaking holds onto the wall instead. Has to be pressed again to get off after reaching the ground.
            if (justPressed) arctic$dismountArmed = !climber.isClimbing();
            if (!sneaking) arctic$dismountArmed = false;
            return existingReturnValue && arctic$dismountArmed;
        }
        if (vehicle instanceof VehicleEntity swimmer && swimmer.canSwimWhileRidden() && vehicle.isTouchingWater()) {
            // Sneaking swims down instead. Only gets off if it was pressed while standing on the ground.
            if (justPressed) arctic$dismountArmed = vehicle.isOnGround();
            if (!sneaking) arctic$dismountArmed = false;
            return existingReturnValue && arctic$dismountArmed;
        }
        if (!(vehicle instanceof FlyingEntity flyer) || !(vehicle instanceof VehicleEntity)) {
            arctic$dismountArmed = false;
            return existingReturnValue;
        }

        boolean isGrounded = flyer.isGrounded();
        boolean notClimbing = !(flyer instanceof LivingEntity le) || !le.isClimbing();

        if (justPressed) arctic$dismountArmed = isGrounded && notClimbing;
        if (!sneaking) arctic$dismountArmed = false;
        return existingReturnValue && arctic$dismountArmed;
    }

    @Inject(method = "tick", at=@At("HEAD"))
    private void dropPlayerTick(CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (arctic$dismountAt < 0) return;
        if (!(player.getVehicle() instanceof DelayedDismount dd)) {
            arctic$dismountAt = -1; // Got off some other way, else the next ride would skip the animation.
            return;
        }
        if (player.age < arctic$dismountAt) return;
        player.stopRiding();
        arctic$dismountAt = -1; // Unlock lock.
        dd.onDismounted();
    }

    @Inject(method = "shouldDismount", at=@At("RETURN"), cancellable = true)
    private void preventDismount(CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        Entity vehicle = player.getVehicle();
        boolean permitDismount = arctic$canDismount(cir.getReturnValue());
        if (!permitDismount){
            cir.setReturnValue(false);
            return;
        }
        boolean shouldJamAnyway = false;
        if (vehicle instanceof DelayedDismount dd) {
            shouldJamAnyway = true; // dropPlayerTick lets them off.
            if (arctic$dismountAt < 0) {
                arctic$dismountAt = player.age + dd.getDismountTime();
                dd.onDismountStart();
            }
        }
        if (shouldJamAnyway) {
            cir.setReturnValue(false); // Jammed because we're dismounting later.
            return;
        }
        // Got past the dismount jam, so we're most likely past the dismount time.
        cir.setReturnValue(permitDismount);
    }


}
