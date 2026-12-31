//Human Made, AI Edited (1 created, 0 deleted, 9 modified)
package com.arcticlibrary.anger;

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

import java.math.BigInteger;
import java.util.UUID;

public record AngerUpdatePacket(UUID uuid, UUID targetUuid, Float amount) implements CustomPayload
{
    public static final CustomPayload.Id<AngerUpdatePacket> ID =
            new CustomPayload.Id<>(ArcticLibrary.id("anger_update"));
    public static final PacketCodec<RegistryByteBuf, AngerUpdatePacket> CODEC = PacketCodec.of(
            AngerUpdatePacket::write,
            AngerUpdatePacket::read);

    private static AngerUpdatePacket read(RegistryByteBuf registryByteBuf) {
        UUID uuid = registryByteBuf.readUuid();
        UUID targetUuid = registryByteBuf.readUuid();
        float amount = registryByteBuf.readFloat();
        return new AngerUpdatePacket(
                uuid,
                targetUuid,
                amount
        );
    }

    private void write(RegistryByteBuf registryByteBuf) {
        registryByteBuf.writeUuid(uuid);
        registryByteBuf.writeUuid(targetUuid);
        registryByteBuf.writeFloat(amount);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public void sendToWorld(ServerWorld serverWorld) {
        serverWorld.getPlayers().forEach(plr-> ServerPlayNetworking.send(plr, this));
    }

    @Environment(EnvType.CLIENT)
    public void onGlobalPacketReceived(ClientPlayNetworking.Context context) {
        //noinspection resource
        MinecraftClient client = context.client();
        ClientWorld clientWorld = client == null ? null : client.world;
        if (client == null || clientWorld == null) return;

        ArcticClientNetworking.addClientEntityManipulationTask(clientWorld, e->e instanceof DynamicAngerable && e.getUuid().equals(this.uuid()), e->{
            DynamicAngerable angerable = (DynamicAngerable)e;
            angerable.setAngerOf(this.targetUuid(), this.amount());
        });
    }
}
