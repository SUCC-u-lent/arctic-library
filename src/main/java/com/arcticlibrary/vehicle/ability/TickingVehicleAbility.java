//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.vehicle.ability;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public record TickingVehicleAbility(Entity entity, PlayerEntity player, Identifier identifier) {
    public TickingVehicleAbility(Entity entity, PlayerEntity player, VehicleAbility ability) {
        this(entity, player, ability.getId());
    }

    public boolean tick(EntityAbilityInstance instance) {
        VehicleAbility ability = getAbility(instance);
        if (ability == null) throw new IllegalStateException("Failed to find ability with id: " + this.identifier);
        return ability.tickBehavior(entity, player);
    }

    public VehicleAbility getAbility(EntityAbilityInstance instance) {
        return instance.getVehicleAbilities()
                .stream()
                .filter(v->v.getId().equals(this.identifier()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof TickingVehicleAbility ta) return ta.identifier.equals(this.identifier);
        return false;
    }
}
