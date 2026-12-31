//Human Made, AI Edited (3 created, 0 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import java.util.*;

import com.arcticlibrary.vehicle.VehicleEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.NotNull;

public interface AbilityVehicle extends VehicleEntity {
    @NotNull EntityAbilityInstance getAbilityInstance();
    List<VehicleAbility> registerVehicleAbilities();
    default void tickAbilities() {
        EntityAbilityInstance abilityInstance = this.getAbilityInstance();
        abilityInstance.tick();
        // Else the bar doesn't know about any cooldown from before the rider got on.
        if (((Entity) this).age % 20 == 0 && ((Entity) this).getControllingPassenger() instanceof ServerPlayerEntity player)
            abilityInstance.sendCooldowns(player);
    }

    default List<VehicleAbility> getVehicleAbilities() {
        return this.getAbilityInstance()
                .getVehicleAbilities();
    }

    default void triggerAbility(Entity entity, ServerPlayerEntity player, VehicleAbility ability, boolean pressed) {
        this.getAbilityInstance()
                .invoke(entity, player, ability, pressed);
    }

    default int getCooldownTimeLeft(VehicleAbility vehicleAbility) {
        return this.getAbilityInstance()
                .getCooldownTimeLeft(vehicleAbility);
    }

    default boolean canUse(PlayerEntity player,VehicleAbility vehicleAbility) {
        return this.getAbilityInstance()
                .canExecute(this,player,vehicleAbility);
    }

    default void triggerCooldown(PlayerEntity player,VehicleAbility ability) {
        this.getAbilityInstance()
                .triggerCooldown(player, ability);
    }
}
