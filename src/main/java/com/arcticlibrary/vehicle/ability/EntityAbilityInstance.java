//Human Made, AI Edited (5 created, 1 deleted, 4 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.ArcticLibrary;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class EntityAbilityInstance {
    private static final Map<UUID, EntityAbilityInstance> INSTANCE_MAP = new HashMap<>();

    private final Map<Identifier, Integer> cooldownMap = new HashMap<>();
    private final List<VehicleAbility> vehicleAbilities = new ArrayList<>();
    private final List<TickingVehicleAbility> tickingAbilities = new ArrayList<>();
    private boolean thirdPerson;
    public NbtElement writeToNbt() {
        NbtList nbtList = new NbtList();
        for (var entry : cooldownMap.entrySet()) {
            NbtCompound compound = new NbtCompound();
            compound.putString("name", entry.getKey().toString());
            compound.putInt("cooldown", entry.getValue());
            nbtList.add(compound);
        }
        return nbtList;
    }

    public void readNbt(NbtList nbtList) {
        this.cooldownMap.clear();
        for (NbtElement element : nbtList) {
            NbtCompound compound = (NbtCompound) element;
            Identifier id = Identifier.tryParse(compound.getString("name"));
            Integer cooldown = compound.getInt("cooldown");
            this.cooldownMap.put(id, cooldown);
        }
    }

    public Map<Identifier, Integer> getCooldownMap() {
        return Map.copyOf(cooldownMap);
    }
    public List<VehicleAbility> getVehicleAbilities() {
        return List.copyOf(vehicleAbilities);
    }
    public List<TickingVehicleAbility> getTickingAbilities() {
        return List.copyOf(tickingAbilities);
    }
    private EntityAbilityInstance() {}
    /** If the rider was in third person when they last used an ability. */
    public void setThirdPerson(boolean thirdPerson) { this.thirdPerson = thirdPerson; }
    /**
     * Where the rider's crosshair starts from. The third person camera is centered on the vehicle at the rider's eye height,
     * so it isn't on the same line as their eyes.
     */
    public Vec3d getAimStart(Entity entity, PlayerEntity player) {
        return this.thirdPerson ? new Vec3d(entity.getX(), player.getEyeY(), entity.getZ()) : player.getEyePos();
    }
    public static <T extends Entity & AbilityVehicle> EntityAbilityInstance create(T entity) {
        if (INSTANCE_MAP.containsKey(entity.getUuid())) return INSTANCE_MAP.get(entity.getUuid());
        EntityAbilityInstance instance = new EntityAbilityInstance();
        List<VehicleAbility> vehicleAbilityList = entity.registerVehicleAbilities();
        AtomicBoolean stop = new AtomicBoolean();
        vehicleAbilityList.forEach(vehicleAbility -> {
            if (!vehicleAbility.canAdd(entity)) {
                stop.set(true);
                ArcticLibrary.LOGGER.error("Invalid ability: {}", vehicleAbility.id);
            }
        });
        if (stop.get()) throw new IllegalStateException("Attempted to include an invalid move, check chosen moves.");
        // Same order as they were registered in, so the slots are always the same.
        for (VehicleAbility vehicleAbility : vehicleAbilityList)
            if (!instance.vehicleAbilities.contains(vehicleAbility)) instance.vehicleAbilities.add(vehicleAbility);
        INSTANCE_MAP.put(entity.getUuid(), instance);
        return instance;
    }
    public void tick() {
        for (TickingVehicleAbility ability : this.getTickingAbilities()) {
            boolean shouldStop = ability.tick(this);
            if (shouldStop) {
                tickingAbilities.remove(ability);
                this.triggerCooldown(ability.player(), ability.getAbility(this));
            }
        }
        cooldownMap.replaceAll((id,val)->val - 1);
        cooldownMap.values().removeIf(value->value <= 0);
    }

    public boolean canExecute(AbilityVehicle vehicle, PlayerEntity player, VehicleAbility ability) {
        var entity = (Entity & AbilityVehicle) vehicle;
        return ability.canUse(entity, player) && ability.canSee(entity, player);
    }

    public int getCooldownTimeLeft(VehicleAbility vehicleAbility) {
        if (tickingAbilities.stream().anyMatch(a->a.identifier().equals(vehicleAbility.getId())))
            return vehicleAbility.getCooldownTicks();
        return cooldownMap.getOrDefault(vehicleAbility.id, -1);
    }

    public void invoke(Entity entity, ServerPlayerEntity player, VehicleAbility ability, boolean pressed) {
        if (getCooldownTimeLeft(ability) > 0) return;
        if (!this.canExecute((AbilityVehicle) entity,player, ability)) return;
        boolean shouldTick = ability.runBehavior(entity, player, pressed);
        if (shouldTick)
            tickingAbilities.add(new TickingVehicleAbility(entity, player, ability));
        else
            this.triggerCooldown(player, ability); // Tells the client as well.
    }

    public void setCooldown(VehicleAbility ability, int ticks) { this.cooldownMap.put(ability.getId(), ticks); }
    void sendCooldowns(ServerPlayerEntity player) {
        this.cooldownMap.forEach((id, ticks)->ServerPlayNetworking.send(player, new VehicleAbilityCooldownPacket(id, ticks)));
    }

    public void triggerCooldown(PlayerEntity player, VehicleAbility ability) {
        if (ability == null) return;
        tickingAbilities.removeIf(a->a.identifier().equals(ability.getId()));
        cooldownMap.put(ability.getId(), ability.getCooldownTicks());
        if (player instanceof ServerPlayerEntity serverPlayerEntity) ServerPlayNetworking.send(serverPlayerEntity,new VehicleAbilityCooldownPacket(ability.id, ability.getCooldownTicks()));
    }
}
