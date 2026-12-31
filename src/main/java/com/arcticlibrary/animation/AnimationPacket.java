//Human Made, AI Edited (2 created, 0 deleted, 8 modified)
package com.arcticlibrary.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.arcticlibrary.ArcticLibrary;
import com.arcticlibrary.network.ArcticClientNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;

import java.math.BigInteger;
import java.util.UUID;

public record AnimationPacket(UUID uuid, AnimationKey animationKey) implements CustomPayload
{
	public static final CustomPayload.Id<AnimationPacket> ID =
		new CustomPayload.Id<>(ArcticLibrary.id("animation_packet"));
	public static final PacketCodec<RegistryByteBuf, AnimationPacket> CODEC = PacketCodec.of(
			AnimationPacket::write,
			AnimationPacket::read);

	private static AnimationPacket read(RegistryByteBuf registryByteBuf) {
		UUID uuid = registryByteBuf.readUuid();
		boolean isTerm = registryByteBuf.readBoolean();
		int byteLength = registryByteBuf.readInt();
		byte[] bytes = new byte[byteLength];
		registryByteBuf.readBytes(bytes);
		return new AnimationPacket(
				uuid,
				new AnimationKey(new BigInteger(bytes), isTerm)
		);
	}

	private void write(RegistryByteBuf registryByteBuf) {
		registryByteBuf.writeUuid(uuid);
		registryByteBuf.writeBoolean(animationKey.isTerm());
		byte[] bytes = animationKey.key().toByteArray();
		registryByteBuf.writeInt(bytes.length);
		registryByteBuf.writeBytes(bytes);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	public void sendToWorld(ServerWorld serverWorld) {
		serverWorld.getPlayers().forEach(plr->ServerPlayNetworking.send(plr, this));
	}

	@Environment(EnvType.CLIENT)
	public void onGlobalPacketReceived(ClientPlayNetworking.Context context) {
        //noinspection resource
        MinecraftClient client = context.client();
		ClientWorld clientWorld = client == null ? null : client.world;
		if (client == null || clientWorld == null) return;

		ArcticClientNetworking.addClientEntityManipulationTask(clientWorld, e->e instanceof CustomAnimatedEntity && e.getUuid().equals(this.uuid()), e->{
			CustomAnimatedEntity animatedEntity = (CustomAnimatedEntity)e;
			animatedEntity.onAnimationReceived(this.animationKey(), false);
		});
	}
}