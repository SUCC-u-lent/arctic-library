//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.anger;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;

import java.util.*;

public class AngerManager {
    public static final int MAX_ANGER = 150;
    private static final int angerDecreasePerTick = 1;
    private int updateTick;
    private final Entity entity;
    private final Map<UUID, Float> ANGER_MAP = new HashMap<>();
    public AngerManager(Entity entity) { this.entity = entity; }
    public void tick() {
        --this.updateTick;
        if (this.updateTick > 0) return;
        this.updateTick = 3;
        Map.copyOf(ANGER_MAP).forEach((k,v)->ANGER_MAP.put(k,v-angerDecreasePerTick));
        ANGER_MAP.values().removeIf(v->v <= 0);
    }
    public void writeNbt(NbtCompound compound) {
        List<Map.Entry<UUID, Float>> highestAnger = ANGER_MAP.entrySet().stream()
                .sorted(Map.Entry.<UUID, Float>comparingByValue().reversed())
                .limit(5)
                .toList();

        compound.putInt("size", highestAnger.size());

        for (int i = 0; i < highestAnger.size(); i++) {
            Map.Entry<UUID, Float> entry = highestAnger.get(i);

            NbtCompound nbtCompound = new NbtCompound();
            nbtCompound.putUuid("uuid", entry.getKey());
            nbtCompound.putFloat("amount", entry.getValue());

            compound.put(String.valueOf(i), nbtCompound);
        }
    }
    public void readNbt(NbtCompound compound) {
        int size = compound.getInt("size");
        for (int i = 0; i < size; i++) {
            NbtCompound nbt = compound.getCompound(String.valueOf(i));
            UUID uuid = nbt.getUuid("uuid");
            float amount = nbt.getFloat("amount");
            ANGER_MAP.put(uuid, amount);
        }
    }

    public void increaseAngerOf(Entity entity, float amount) {
        increaseAngerOf(entity.getUuid(), amount);
    }
    public void setAngerOf(Entity entity, float amount) {
        setAngerOf(entity.getUuid(), amount);
    }

    private void sendUpdate(UUID uuid, float amount) {
        if (!(this.entity.getWorld() instanceof ServerWorld serverWorld)) return;
        new AngerUpdatePacket(this.entity.getUuid(), uuid, amount).sendToWorld(serverWorld);
    }

    public void increaseAngerOf(UUID uuid, float amount) {
        float currentValue = ANGER_MAP.getOrDefault(uuid, 0f);
        float newValue = Math.min(currentValue + amount, MAX_ANGER);
        ANGER_MAP.put(uuid, newValue);
        if (currentValue != newValue) sendUpdate(uuid, amount);
    }
    public void setAngerOf(UUID uuid, float amount) {
        float currentValue = ANGER_MAP.getOrDefault(uuid, 0f);
        ANGER_MAP.put(uuid, Math.min(amount,MAX_ANGER));
        if (currentValue != amount) sendUpdate(uuid, amount);
    }

    public float getAngerOf(Entity entity) {
        return this.getAngerOf(entity.getUuid());
    }

    public float getAngerOf(UUID uuid) {
        return ANGER_MAP.getOrDefault(uuid, 0f);
    }

    public boolean isAngry() {
        return ANGER_MAP.values().stream().anyMatch(f->f>0);
    }
}