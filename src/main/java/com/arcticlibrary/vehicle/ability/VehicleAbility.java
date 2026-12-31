//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

/**
 * A single ability exposed by an {@link AbilityVehicle}.
 */
public abstract class VehicleAbility {
    public record AbilityId(Identifier id){
        public AbilityId(String path) { this(ArcticLibrary.id(path)); }
    }
    Identifier id;
    Identifier icon;
    Activation activation;
    int cooldownTicks;

    // region Setting Builders
    protected abstract AbilityId createId();
    protected abstract Identifier createIcon();
    protected abstract Activation createActivation();
    protected abstract int createCooldownTicks();
    // endregion

    // region ActivationConditions
    protected boolean canAdd(Entity entity) { return true; }
    protected boolean canUse(Entity entity, PlayerEntity player) { return true; }
    public boolean canSee(Entity entity, PlayerEntity player) { return true; }
    // endregion

    protected boolean shouldTick(Entity entity, PlayerEntity player) { return false; }
    protected boolean keepRunning(Entity entity, PlayerEntity player) { return false; }
    protected abstract boolean doStart(Entity entity, PlayerEntity player, boolean pressed);
    protected abstract void start(Entity entity, PlayerEntity player);
    protected abstract void tick(Entity entity, PlayerEntity player);
    protected abstract void stop(Entity entity, PlayerEntity player);

    /** @return True if behaviour should tick. */
    public final boolean runBehavior(Entity entity, PlayerEntity player, boolean pressed) {
        if (!doStart(entity,player,pressed)) return false;
        start(entity,player);
        boolean keepRunning = keepRunning(entity,player);
        if (!keepRunning) stop(entity,player);
        return keepRunning;
    }

    /** @return True if the behaviour should stop */
    public final boolean tickBehavior(Entity entity, PlayerEntity player) {
        if (!keepRunning(entity, player)) {
            stop(entity,player);
            return true;
        }
        if (shouldTick(entity, player)) tick(entity,player);
        return false;
    }

    public VehicleAbility() {
        this.id = createId()
                .id();
        this.icon = createIcon();
        this.activation = createActivation();
        this.cooldownTicks = createCooldownTicks();
    }

    public VehicleAbility(String name,Identifier icon, Activation activation, int cooldownTicks) {
        this(ArcticLibrary.id(name), icon, activation, cooldownTicks);
    }
    public VehicleAbility(Identifier id,Identifier icon, Activation activation, int cooldownTicks) {
        this();
        this.id = id;
        this.icon = icon;
        this.activation = activation;
        this.cooldownTicks = cooldownTicks;
    }

    public boolean isOf(String name) {
        return this.id.getPath().equalsIgnoreCase(name);
    }
    public boolean isOf(Identifier id) {
        return this.id.equals(id);
    }
    @Override
    public boolean equals(Object obj) {
        if (obj instanceof VehicleAbility av) return av.id.equals(this.id);
        return false;
    }

    public Identifier getId() {
        return id;
    }

    public Identifier getIcon() {
        return icon;
    }

    /** The icon to show for this entity, override it if it depends on what the entity is doing. */
    public Identifier getIcon(Entity entity) {
        return this.getIcon();
    }

    public Activation getActivation() {
        return activation;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }
}
