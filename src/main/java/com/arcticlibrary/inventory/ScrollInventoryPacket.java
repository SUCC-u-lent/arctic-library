//Human Made, AI Edited (2 created, 0 deleted, 4 modified)
package com.arcticlibrary.inventory;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.arcticlibrary.ArcticLibrary;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Scrollbar moved: tells the server the new top row. (The vanilla button packet is a byte, too small.) */
public record ScrollInventoryPacket(int syncId, double row) implements CustomPayload {
	public static final Id<ScrollInventoryPacket> ID = new Id<>(ArcticLibrary.id("scroll_inventory"));
	public static final PacketCodec<RegistryByteBuf, ScrollInventoryPacket> CODEC = PacketCodec.tuple(
		PacketCodecs.VAR_INT, ScrollInventoryPacket::syncId,
		PacketCodecs.DOUBLE, ScrollInventoryPacket::row,
		ScrollInventoryPacket::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(ID, CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ID, (packet, context) -> {
			var player = context.player();
			if (player.currentScreenHandler instanceof ScrollableInventoryHandler handler
				&& handler.syncId == packet.syncId()) {
				handler.scrollToAndSync(packet.row());
			}
		});
	}

	@Environment(EnvType.CLIENT)
	public void send() {
		if (ClientPlayNetworking.canSend(ID)) ClientPlayNetworking.send(this);
	}
}
