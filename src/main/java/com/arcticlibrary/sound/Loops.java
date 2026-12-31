//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.sound;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

public final class Loops {
    private Loops() {}

    public static final int FOREVER = -1;
    private static final int STOP = 0;

    public static void registerPayload() {
        PayloadTypeRegistry.playS2C().register(LoopPayload.ID, LoopPayload.CODEC);
    }

    public static void start(Entity follows, SoundEvent sound, int key, float volume, float pitch, int ticks) {
        send(follows, new LoopPayload(sound.getId(), key, follows.getId(), Vec3d.ZERO, volume, pitch, ticks));
    }

    public static void stop(Entity follows, SoundEvent sound, int key) {
        send(follows, new LoopPayload(sound.getId(), key, follows.getId(), Vec3d.ZERO, 1f, 1f, STOP));
    }

    public static void startAt(ServerWorld world, Vec3d pos, double range, SoundEvent sound, int key, float volume, float pitch, int ticks) {
        sendNear(world, pos, range, new LoopPayload(sound.getId(), key, -1, pos, volume, pitch, ticks));
    }

    public static void stopAt(ServerWorld world, Vec3d pos, double range, SoundEvent sound, int key) {
        sendNear(world, pos, range, new LoopPayload(sound.getId(), key, -1, pos, 1f, 1f, STOP));
    }

    private static void send(Entity trackedBy, LoopPayload payload) {
        for (ServerPlayerEntity player : PlayerLookup.tracking(trackedBy)) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static void sendNear(ServerWorld world, Vec3d pos, double range, LoopPayload payload) {
        for (ServerPlayerEntity player : PlayerLookup.around(world, pos, range)) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}