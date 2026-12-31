//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.sound;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.Map;

public final class LoopsClient {
    private LoopsClient() {}

    private record LoopKey(Identifier sound, int entityId, int key) {}

    private static final Map<LoopKey, LoopingSound> ACTIVE = new HashMap<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(LoopPayload.ID, (payload, context) -> {
            MinecraftClient client = context.client();
            ClientWorld world = client.world;
            if (world == null) return;
            SoundManager sounds = client.getSoundManager();

            ACTIVE.values().removeIf(LoopingSound::isDone);

            LoopKey key = new LoopKey(payload.sound(), payload.entityId(), payload.key());
            LoopingSound old = ACTIVE.remove(key);
            if (old != null) sounds.stop(old);
            if (payload.ticks() == 0) return;

            Entity follows = null;
            if (payload.entityId() >= 0) {
                follows = world.getEntityById(payload.entityId());
                if (follows == null) return;
            }

            LoopingSound sound = new LoopingSound(
                    SoundEvent.of(payload.sound()),
                    SoundCategory.HOSTILE,
                    payload.volume(),
                    payload.pitch(),
                    follows,
                    payload.pos(),
                    payload.ticks());
            ACTIVE.put(key, sound);
            sounds.play(sound);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ACTIVE.clear());
    }

    public static class LoopingSound extends MovingSoundInstance {
        private final Entity follows;
        private final int maxTicks;
        private int age = 0;

        public LoopingSound(SoundEvent sound, SoundCategory category, float volume, float pitch, Entity follows, Vec3d pos, int maxTicks) {
            super(sound, category, Random.create());
            this.repeat = true;
            this.repeatDelay = 0;
            this.volume = volume;
            this.pitch = pitch;
            this.follows = follows;
            this.maxTicks = maxTicks;
            if (follows != null) {
                this.x = follows.getX();
                this.y = follows.getY();
                this.z = follows.getZ();
            } else {
                this.x = pos.x;
                this.y = pos.y;
                this.z = pos.z;
            }
        }

        @Override
        public void tick() {
            if (this.follows != null) {
                if (this.follows.isRemoved()) {
                    setDone();
                    return;
                }
                this.x = this.follows.getX();
                this.y = this.follows.getY();
                this.z = this.follows.getZ();
            }
            if (this.maxTicks > 0 && ++this.age >= this.maxTicks) {
                setDone();
            }
        }
    }
}