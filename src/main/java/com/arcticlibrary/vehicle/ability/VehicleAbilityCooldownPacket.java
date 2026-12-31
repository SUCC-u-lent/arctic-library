//Human Made, AI Edited (4 created, 1 deleted, 7 modified)
package com.arcticlibrary.vehicle.ability;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.arcticlibrary.ArcticLibrary;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Client-to-server request to activate an ability on the player's current mount.
 * The server resolves the ability from the mount itself; clients cannot send
 * arbitrary ability behaviour or entity references.
 */
public record VehicleAbilityCooldownPacket(Identifier abilityId, int ticks) implements CustomPayload {
    public static final Id<VehicleAbilityCooldownPacket> ID =
            new Id<>(ArcticLibrary.id("vehicle_ability_cd"));
    public static final PacketCodec<RegistryByteBuf, VehicleAbilityCooldownPacket> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, VehicleAbilityCooldownPacket::abilityId,
            PacketCodecs.VAR_INT, VehicleAbilityCooldownPacket::ticks,
            VehicleAbilityCooldownPacket::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    @Environment(EnvType.CLIENT)
    public void onGlobalPacketReceived(ClientPlayNetworking.Context context) {
        MinecraftClient client = context.client();
        if (client == null) return;
        client.execute(()->activate(context.player(),this));
    }

    @Environment(EnvType.CLIENT)
    private static void activate(ClientPlayerEntity player, VehicleAbilityCooldownPacket packet) {
        Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof AbilityVehicle abilityVehicle)) return;
        if (!abilityVehicle.getSeatUsers().contains(player)) return;

        VehicleAbility ability = abilityVehicle.getVehicleAbilities().stream()
                .filter(candidate -> candidate.getId().equals(packet.abilityId()))
                .findFirst()
                .orElse(null);
        if (ability == null) return;

        abilityVehicle.getAbilityInstance().setCooldown(ability, packet.ticks());
    }
}
