//Human Made, AI Edited (0 created, 1 deleted, 5 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.entity.FlyingEntity;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import com.arcticlibrary.utils.Vec3dUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.*;

public class StompAbility extends VehicleAbility {
    @Override
    protected AbilityId createId() {
        return new AbilityId("stomp_ability");
    }

    @Override
    protected Identifier createIcon() {
        return Identifier.ofVanilla("textures/mob_effect/speed.png");
    }

    @Override
    protected Activation createActivation() {
        return Activation.PRESS;
    }

    @Override
    protected int createCooldownTicks() {
        return 120;
    }
    List<Entity> possibleEntities;
    int startTick;

    @Override
    protected boolean canUse(Entity entity, PlayerEntity player) {
        World world = entity.getWorld();
        Box boundingBox = entity.getBoundingBox().expand(4);
        possibleEntities = world.getOtherEntities(entity, boundingBox, e->!entity.hasPassenger(e));
        if (entity instanceof FlyingEntity f && f.isFlying()) possibleEntities.clear();
        return !possibleEntities.isEmpty();
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        if (!pressed) return false;
        if (possibleEntities == null || possibleEntities.isEmpty()) return false;
        possibleEntities.sort(Comparator.comparing(e->e.distanceTo(entity)));
        return true;
    }

    @Override
    protected void start(Entity entity, PlayerEntity player) {
        this.startTick = entity.age;
        if (entity instanceof CustomAnimatedEntity e) e.sendAnimation(-10);
    }

    @Override
    protected boolean keepRunning(Entity entity, PlayerEntity player) {
        return entity.age - this.startTick < 21;
    }

    @Override
    protected boolean shouldTick(Entity entity, PlayerEntity player) {
        return true;
    }

    @Override
    protected void tick(Entity entity, PlayerEntity player) {
        var livingEntity = (LivingEntity & AbilityVehicle) entity;
        int tickDifference = entity.age - this.startTick;
        if (tickDifference < 20) return;
        List<Entity> entities = entity.getWorld().getOtherEntities(entity, entity.getBoundingBox().expand(4), e->e instanceof LivingEntity le && livingEntity.canSee(e) && livingEntity.canTarget(le) && !livingEntity.isTeammate(e));
        for (Entity e : entities) {
            Vec3d dir = Vec3dUtils.direction(entity.getPos(), e.getPos());
            double distance = Vec3dUtils.distance(entity.getPos(), e.getPos());
            Vec3d velocity = dir.add(0,0.4,0).multiply(distance / 2);
            e.addVelocity( velocity ); // Since this only triggers exactly on the 20'th tick it wont be too crazy.
        }
    }

    @Override
    protected void stop(Entity entity, PlayerEntity player) {
        this.possibleEntities.clear();
        this.startTick = 0;
    }
}
