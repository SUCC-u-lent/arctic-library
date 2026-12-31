//Human Made, AI Edited (0 created, 1 deleted, 4 modified)
package com.arcticlibrary.telegraph;

import com.arcticlibrary.ArcticLibrary;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class Shapes {
    private Shapes() {}

    public static final Identifier BOX = ArcticLibrary.id("box");
    public static final Identifier BEAM = ArcticLibrary.id("beam");

    public static void registerPayload() {
        PayloadTypeRegistry.playS2C().register(ShapePayload.ID, ShapePayload.CODEC);
    }

    public static void send(Entity trackedBy, ShapeSpec spec) {
        ShapePayload payload = new ShapePayload(spec);
        for (ServerPlayerEntity player : PlayerLookup.tracking(trackedBy)) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void sendNear(ServerWorld world, Vec3d pos, double range, ShapeSpec spec) {
        ShapePayload payload = new ShapePayload(spec);
        for (ServerPlayerEntity player : PlayerLookup.around(world, pos, range)) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void cancel(Entity trackedBy, Identifier type, int key) {
        send(trackedBy, ShapeSpec.of(type).key(key).ticks(0).build());
    }
}