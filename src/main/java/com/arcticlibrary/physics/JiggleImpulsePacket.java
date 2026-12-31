//Human Made, AI Edited (1 created, 0 deleted, 9 modified)
package com.arcticlibrary.physics;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.arcticlibrary.ArcticLibrary;
import com.arcticlibrary.network.ArcticClientNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.math.BigInteger;
import java.util.UUID;

public record JiggleImpulsePacket(UUID uuid, String bone, Vec3d force) implements CustomPayload
{
	public static final Id<JiggleImpulsePacket> ID =
		new Id<>(ArcticLibrary.id("jiggle_impulse"));
	public static final PacketCodec<RegistryByteBuf, JiggleImpulsePacket> CODEC = PacketCodec.of(
			JiggleImpulsePacket::write,
			JiggleImpulsePacket::read);

	private static JiggleImpulsePacket read(RegistryByteBuf registryByteBuf) {
		return new JiggleImpulsePacket(
				registryByteBuf.readUuid(),
				registryByteBuf.readString(),
				registryByteBuf.readVec3d()
		);
	}

	private void write(RegistryByteBuf registryByteBuf) {
		registryByteBuf.writeUuid(uuid);
		registryByteBuf.writeString(bone);
		registryByteBuf.writeVec3d(force);
	}

	@Override
	public Id<? extends CustomPayload> getId() {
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

		ArcticClientNetworking.addClientEntityManipulationTask(clientWorld, e->e instanceof JigglyEntity && e.getUuid().equals(this.uuid()), e->{
			JigglyEntity jigglyEntity = (JigglyEntity)e;
			jigglyEntity.applyJiggleForce(bone, force);
		});
	}
}