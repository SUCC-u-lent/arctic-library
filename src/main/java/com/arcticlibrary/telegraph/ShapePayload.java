//Human Made, AI Edited (0 created, 1 deleted, 3 modified)
package com.arcticlibrary.telegraph;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ShapePayload(ShapeSpec spec) implements CustomPayload {
    public static final Id<ShapePayload> ID = new Id<>(ArcticLibrary.id("shape"));

    public static final PacketCodec<RegistryByteBuf, ShapePayload> CODEC = PacketCodec.of(
            (payload, buf) -> payload.spec().write(buf),
            buf -> new ShapePayload(ShapeSpec.read(buf))
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}