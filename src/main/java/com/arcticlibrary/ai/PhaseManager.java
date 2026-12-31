//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.MathHelper;

import java.util.function.Consumer;


public class PhaseManager<E extends LivingEntity> {
    private final int phaseCount;
    private final E entity;
    private final int healToPhaseTicks;

    private int currentPhase;
    private float prevPhaseHealth;
    private float nextPhaseHealth;

    private float healingStartHealth;
    private float healingTargetHealth;
    private int healingTick = -1;

    public PhaseManager(E entity, int phaseCount, int healToPhaseTicks) {
        if (phaseCount < 1) {
            throw new IllegalArgumentException("phaseCount must be at least 1");
        }

        this.entity = entity;
        this.phaseCount = phaseCount;
        this.healToPhaseTicks = healToPhaseTicks;

        this.currentPhase = 0;
        this.prevPhaseHealth = entity.getMaxHealth();
        this.nextPhaseHealth = this.prevPhaseHealth - healthLostPerPhase();
    }

    public NbtCompound writeToNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("phase", this.currentPhase);
        nbt.putFloat("prevPhaseHealth", this.prevPhaseHealth);
        nbt.putFloat("nextPhaseHealth", this.nextPhaseHealth);
        nbt.putFloat("healingStartHealth", this.healingStartHealth);
        nbt.putFloat("healingTargetHealth", this.healingTargetHealth);
        nbt.putInt("healingTick", this.healingTick);
        return nbt;
    }
    public void readNbt(NbtCompound nbt) {
        this.currentPhase = nbt.getInt("phase");
        this.prevPhaseHealth = nbt.getFloat("prevPhaseHealth");
        this.nextPhaseHealth = nbt.getFloat("nextPhaseHealth");
        this.healingStartHealth = nbt.getFloat("healingStartHealth");
        this.healingTargetHealth = nbt.getFloat("healingTargetHealth");
        this.healingTick = nbt.getInt("healingTick");
    }

    private float healthLostPerPhase() {
        return this.entity.getMaxHealth() / this.phaseCount;
    }

    public int getCurrentPhase() {
        return this.currentPhase;
    }

    public float getNextPhaseHealth() {
        return this.nextPhaseHealth;
    }

    public boolean shouldPhase() {
        return this.currentPhase < this.phaseCount - 1
                && this.entity.getHealth() < this.nextPhaseHealth;
    }

    @SafeVarargs
    public final void triggerPhase(Consumer<PhaseManager<E>>... onPhasing) {
        if (!shouldPhase()) return;

        this.prevPhaseHealth = this.nextPhaseHealth;
        this.nextPhaseHealth -= healthLostPerPhase();
        this.currentPhase++;

        // Capture the health at the moment the phase is triggered.
        this.healingStartHealth = this.entity.getHealth();
        this.healingTargetHealth = this.prevPhaseHealth;
        this.healingTick = 0;

        for (Consumer<PhaseManager<E>> consumer : onPhasing) {
            consumer.accept(this);
        }

        // Instantly heal if gradual healing is disabled.
        if (this.healToPhaseTicks <= 0) {
            this.entity.setHealth(this.healingTargetHealth);
            this.healingTick = -1;
        }
    }

    @SafeVarargs
    public final void tick(Consumer<PhaseManager<E>>... onPhasing) {
        this.triggerPhase(onPhasing);

        if (this.healingTick < 0) return;

        this.healingTick++;

        float progress = Math.min(
                (float) this.healingTick / this.healToPhaseTicks,
                1.0f
        );

        float health = MathHelper.lerp(
                progress,
                this.healingStartHealth,
                this.healingTargetHealth
        );

        this.entity.setHealth(health);

        if (progress >= 1.0f) {
            this.healingTick = -1;
        }
    }
}

