//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.sound;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record LoopPayload(Identifier sound, int key, int entityId, Vec3d pos, float volume, float pitch, int ticks) implements CustomPayload {
    public static final Id<LoopPayload> ID = new Id<>(ArcticLibrary.id("loop"));

    public static final PacketCodec<RegistryByteBuf, LoopPayload> CODEC = PacketCodec.of(
            (payload, buf) -> payload.write(buf),
            LoopPayload::read
    );

    private void write(PacketByteBuf buf) {
        buf.writeIdentifier(sound);
        buf.writeVarInt(key);
        buf.writeVarInt(entityId + 1);
        buf.writeDouble(pos.x);
        buf.writeDouble(pos.y);
        buf.writeDouble(pos.z);
        buf.writeFloat(volume);
        buf.writeFloat(pitch);
        buf.writeVarInt(ticks + 1);
    }

    private static LoopPayload read(PacketByteBuf buf) {
        Identifier sound = buf.readIdentifier();
        int key = buf.readVarInt();
        int entityId = buf.readVarInt() - 1;
        Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
        float volume = buf.readFloat();
        float pitch = buf.readFloat();
        int ticks = buf.readVarInt() - 1;
        return new LoopPayload(sound, key, entityId, pos, volume, pitch, ticks);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}