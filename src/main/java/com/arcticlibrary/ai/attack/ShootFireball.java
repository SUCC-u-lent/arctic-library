//Human Made, AI Edited (0 created, 1 deleted, 5 modified)
package com.arcticlibrary.ai.attack;

import com.mojang.datafixers.util.*;
import com.arcticlibrary.ai.ArcticMemories;
import com.arcticlibrary.entity.ShootingEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;
import java.util.function.BiFunction;

public class ShootFireball<E extends MobEntity & ShootingEntity> extends ExtendedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(2)
                .noMemory(ArcticMemories.FIREBALL_COOLDOWN.get())
                .hasMemory(MemoryModuleType.ATTACK_TARGET);
    }

    BiFunction<E, LivingEntity, Integer> fireballCooldown = (e,t)->35;
    protected BiFunction<E, LivingEntity, Integer> fireballStrength = (e, t)->1;

    public ShootFireball<E> setFireballCooldown(int cooldown) {
        this.fireballCooldown = (e,t)->cooldown;
        return this;
    }
    public ShootFireball<E> setFireballCooldown(BiFunction<E, LivingEntity, Integer> func) {
        this.fireballCooldown = func;
        return this;
    }
    public ShootFireball<E> setFireballStrength(int strength) {
        this.fireballStrength = (e,t)->strength;
        return this;
    }
    public ShootFireball<E> setFireballStrength(BiFunction<E, LivingEntity, Integer> func) {
        this.fireballStrength = func;
        return this;
    }

    LivingEntity target;

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        this.target = BrainUtils.getTargetOfEntity(entity);
        return super.shouldRun(world, entity) && this.target != null;
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        int fireballCooldown = this.fireballCooldown.apply(entity, this.target);
        if (shoot(entity, this.target)) BrainUtils.setForgettableMemory(entity, ArcticMemories.FIREBALL_COOLDOWN.get(), Unit.INSTANCE, fireballCooldown);
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        this.target = null;
    }

    protected boolean shoot(E entity, LivingEntity target) {
        return entity.shootAt(target);
    }
}
