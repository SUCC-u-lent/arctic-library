//Human Made, AI Edited (0 created, 1 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.vehicle.GrabbingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.*;

public class GrabEntityAbility extends VehicleAbility {
    @Override
    protected AbilityId createId() {
        return new AbilityId("grab_entity");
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

    List<Entity> possibleEntities;

    @Override
    protected boolean canUse(Entity entity, PlayerEntity player) {
        World world = entity.getWorld();
        Box boundingBox = entity.getBoundingBox().expand(2);
        possibleEntities = world.getOtherEntities(entity, boundingBox, e->!entity.hasPassenger(e));
        return !possibleEntities.isEmpty();
    }

    @Override
    protected int createCooldownTicks() {
        return 120;
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        if (!pressed) return false;
        var thisEntity = (Entity & AbilityVehicle & GrabbingEntity) entity;
        if (possibleEntities == null) return false;
        possibleEntities.sort(Comparator.comparing(e->e.distanceTo(entity)));
        Entity targetEntity = possibleEntities.isEmpty() ? null : possibleEntities.getFirst();
        if (targetEntity != null) thisEntity.grab(targetEntity);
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
