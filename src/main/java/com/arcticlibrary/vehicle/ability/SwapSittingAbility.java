//Human Made, AI Edited (0 created, 3 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.entity.SittableEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public class SwapSittingAbility extends VehicleAbility {
    private static final Identifier SITTING_ICON = Identifier.of("textures/mob_effect/speed.png");
    private static final Identifier WALKING_ICON = Identifier.of("textures/item/minecart.png");

    @Override
    protected AbilityId createId() {
        return new AbilityId("swap_sitting");
    }

    @Override
    protected Identifier createIcon() {
        return SITTING_ICON;
    }

    @Override
    public Identifier getIcon(Entity entity) {
        return entity instanceof SittableEntity sittable && !sittable.isSitting() ? WALKING_ICON : super.getIcon(entity);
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
        return entity instanceof SittableEntity;
    }

    @Override
    protected boolean doStart(Entity entity, PlayerEntity player, boolean pressed) {
        return pressed;
    }

    @Override
    protected void start(Entity entity, PlayerEntity player) {
        var sittable = (Entity & SittableEntity) entity;
        sittable.setSitting(!sittable.isSitting());
    }

    @Override
    protected void tick(Entity entity, PlayerEntity player) {

    }

    @Override
    protected void stop(Entity entity, PlayerEntity player) {

    }
}
