//Human Made, AI Edited (0 created, 2 deleted, 4 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.ArcticLibrary;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Client-to-server request to activate an ability on the player's current mount.
 * The server resolves the ability from the mount itself; clients cannot send
 * arbitrary ability behaviour or entity references.
 */
public record VehicleAbilityPacket(Identifier abilityId, boolean pressed, boolean thirdPerson) implements CustomPayload {
    public static final Id<VehicleAbilityPacket> ID =
            new Id<>(ArcticLibrary.id("vehicle_ability"));
    public static final PacketCodec<RegistryByteBuf, VehicleAbilityPacket> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, VehicleAbilityPacket::abilityId,
            PacketCodecs.BOOL, VehicleAbilityPacket::pressed,
            PacketCodecs.BOOL, VehicleAbilityPacket::thirdPerson,
            VehicleAbilityPacket::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, VehicleAbilityPacket::receive);
    }

    private static void receive(VehicleAbilityPacket packet, ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        context.server().execute(() -> activate(player, packet));
    }

    private static void activate(ServerPlayerEntity player, VehicleAbilityPacket packet) {
        Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof AbilityVehicle abilityVehicle)) return;
        if (!abilityVehicle.getSeatUsers().contains(player) || vehicle.getControllingPassenger() != player) return;

        VehicleAbility ability = abilityVehicle.getVehicleAbilities().stream()
                .filter(candidate -> candidate.getId().equals(packet.abilityId()))
                .findFirst()
                .orElse(null);
        if (ability == null) return;

        abilityVehicle.getAbilityInstance().setThirdPerson(packet.thirdPerson());
        abilityVehicle.triggerAbility(vehicle, player, ability, packet.pressed());
    }
}
