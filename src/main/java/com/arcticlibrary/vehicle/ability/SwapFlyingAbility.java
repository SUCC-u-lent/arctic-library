//Human Made, AI Edited (0 created, 1 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.entity.FlyingEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public class SwapFlyingAbility extends VehicleAbility {
    private static final Identifier WALKING_ICON = Identifier.of("textures/mob_effect/speed.png");

    @Override
    protected AbilityId createId() {
        return new AbilityId("swap_flying");
    }

    @Override
    protected Identifier createIcon() {
        return Identifier.of("textures/item/feather.png");
    }

    @Override
    public Identifier getIcon(Entity entity) {
        return entity instanceof FlyingEntity flyer && !flyer.isFlying() ? WALKING_ICON : super.getIcon(entity);
    }

    @Override
    protected Activation createActivation() {
        return Activation.PRESS;
    }

    @Override
    protected int createCooldownTicks() {
        return 40;
    }

    @Override
    protected boolean canAdd(Entity entity) {
        return entity instanceof FlyingEntity;
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        return pressed;
    }

    @Override
    protected void start(Entity entity, PlayerEntity player) {
        var flyer = (Entity & FlyingEntity) entity;
        flyer.setFlying(!flyer.isFlying());
    }

    @Override
    protected void tick(Entity entity, PlayerEntity player) {

    }

    @Override
    protected void stop(Entity entity, PlayerEntity player) {

    }
}
