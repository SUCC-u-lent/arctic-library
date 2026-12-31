//Human Made, AI Edited (2 created, 0 deleted, 4 modified)
package com.arcticlibrary.vehicle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.arcticlibrary.ArcticLibrary;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Uuids;

import java.util.UUID;

public record PreventDismountPacket(UUID uuid, boolean dismountDenied) implements CustomPayload
{
	public static final Id<PreventDismountPacket> ID =
		new Id<>(ArcticLibrary.id("dismount_packet"));
	public static final PacketCodec<RegistryByteBuf, PreventDismountPacket> CODEC = PacketCodec.tuple(
			Uuids.PACKET_CODEC, PreventDismountPacket::uuid,
			PacketCodecs.BOOL, PreventDismountPacket::dismountDenied,
			PreventDismountPacket::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	public void sendToWorld(ServerWorld serverWorld) {
		serverWorld.getPlayers().forEach(plr->ServerPlayNetworking.send(plr, this));
	}
	public void send(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player,this);
	}

	@Environment(EnvType.CLIENT)
	public void onGlobalPacketReceived(ClientPlayNetworking.Context context) {
        //noinspection resource
        MinecraftClient client = context.client();
		PlayerEntity player = client == null ? null : client.player;
		ClientWorld clientWorld = client == null ? null : client.world;
		if (client == null || clientWorld == null || player == null) return;
		if (this.dismountDenied) PlayerDismountState.preventDismount(player);
		else PlayerDismountState.allowDismount(player);
	}
}