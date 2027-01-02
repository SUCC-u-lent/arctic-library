//Human Made, AI Edited (7 created, 18 deleted, 16 modified)
package com.arcticlibrary.mixin.vehicle;

import com.arcticlibrary.entity.FlyingEntity;
import com.arcticlibrary.vehicle.VehicleEntity;
import com.arcticlibrary.wall_walking.WallWalker;
import com.arcticlibrary.vehicle.PlayerDismountState;
import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.*;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    @Unique private boolean arctic$wasSneaking;
    /** True when the current sneak press started while the vehicle was grounded (or not on a wall). */
    @Unique private boolean arctic$dismountArmed;

    @Inject(method = "shouldDismount", at=@At("RETURN"), cancellable = true)
    private void preventDismount(CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (!PlayerDismountState.isDismountAllowed(player.getUuid())) {
            cir.setReturnValue(false);
            return;
        }

        boolean sneaking = player.isSneaking();
        boolean justPressed = sneaking && !arctic$wasSneaking;
        arctic$wasSneaking = sneaking;

        Entity vehicle = player.getVehicle();
        if (vehicle instanceof WallWalker && vehicle instanceof LivingEntity climber) {
            // Sneaking holds onto the wall instead. Has to be pressed again to get off after reaching the ground.
            if (justPressed) arctic$dismountArmed = !climber.isClimbing();
            if (!sneaking) arctic$dismountArmed = false;
            cir.setReturnValue(cir.getReturnValue() && arctic$dismountArmed);
            return;
        }
        if (vehicle instanceof VehicleEntity swimmer && swimmer.canSwimWhileRidden() && vehicle.isTouchingWater()) {
            // Sneaking swims down instead. Only gets off if it was pressed while standing on the ground.
            if (justPressed) arctic$dismountArmed = vehicle.isOnGround();
            if (!sneaking) arctic$dismountArmed = false;
            cir.setReturnValue(cir.getReturnValue() && arctic$dismountArmed);
            return;
        }
        if (!(vehicle instanceof FlyingEntity flyer) || !(vehicle instanceof VehicleEntity)) {
            arctic$dismountArmed = false;
            return;
        }

        boolean isGrounded = flyer.isGrounded();
        boolean notClimbing = !(flyer instanceof LivingEntity le) || !le.isClimbing();

        if (justPressed) arctic$dismountArmed = isGrounded && notClimbing;
        if (!sneaking) arctic$dismountArmed = false;
        cir.setReturnValue(cir.getReturnValue() && arctic$dismountArmed);
    }


}
