//Human Made, AI Edited (0 created, 1 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.vehicle.GrabbingEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.*;

public class DropEntityAbility extends VehicleAbility {
    @Override
    protected AbilityId createId() {
        return new AbilityId("drop_entity");
    }

    @Override
    protected Identifier createIcon() {
        return Identifier.of("textures/item/lead.png");
    }

    @Override
    protected Activation createActivation() {
        return Activation.PRESS;
    }

    @Override
    protected boolean canAdd(Entity entity) {
        return entity instanceof GrabbingEntity;
    }

    @Override
    protected boolean canUse(Entity entity, PlayerEntity player) {
        AbilityVehicle abilityVehicle = (AbilityVehicle) entity;
        Entity lastEntity = entity.getPassengerList().getLast();
        if (lastEntity != null && abilityVehicle instanceof Tameable t && t.getOwnerUuid() != null && lastEntity.getUuid().equals(t.getOwnerUuid())) return false;
        return entity.getPassengerList().size() > 1 || !entity.getPassengerList().stream().allMatch(e -> abilityVehicle.getSeatUsers().stream().anyMatch(r -> e.getUuid().equals(r.getUuid())));
    }

    @Override
    protected int createCooldownTicks() {
        return 40;
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        if (!pressed) return false;
        var thisEntity = (Entity & AbilityVehicle & GrabbingEntity) entity;
        thisEntity.grab(null); // Drop last.
        return true;
    }

    @Override
    protected void start(Entity entity, PlayerEntity player) {

    }

    @Override
    protected void tick(Entity entity, PlayerEntity player) {

    }

    @Override
    protected void stop(Entity entity, PlayerEntity player) {

    }
}
