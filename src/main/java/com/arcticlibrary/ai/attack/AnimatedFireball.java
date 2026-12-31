//Human Made, AI Edited (0 created, 0 deleted, 8 modified)
package com.arcticlibrary.ai.attack;

import com.mojang.datafixers.util.*;
import com.arcticlibrary.ai.ArcticMemories;
import com.arcticlibrary.entity.ShootingEntity;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import com.arcticlibrary.utils.Vec3dUtils;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.tslat.smartbrainlib.api.core.behaviour.DelayedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;
import java.util.function.*;

public class AnimatedFireball<E extends MobEntity & CustomAnimatedEntity & ShootingEntity> extends DelayedBehaviour<E> {
    public AnimatedFireball(int delayTicks) {
        super(delayTicks);
    }
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(2)
                .noMemory(ArcticMemories.FIREBALL_COOLDOWN.get())
                .hasMemory(MemoryModuleType.ATTACK_TARGET);
    }

    BiFunction<E, LivingEntity, Integer> fireballCooldown = (e,t)->35;
    protected BiFunction<E, LivingEntity, Integer> fireballStrength = (e, t)->e.getExplosionPower();

    public AnimatedFireball<E> setFireballCooldown(int cooldown) {
        this.fireballCooldown = (e,t)->cooldown;
        return this;
    }
    public AnimatedFireball<E> setFireballCooldown(BiFunction<E, LivingEntity, Integer> func) {
        this.fireballCooldown = func;
        return this;
    }
    public AnimatedFireball<E> setFireballStrength(int strength) {
        this.fireballStrength = (e,t)->strength;
        return this;
    }
    public AnimatedFireball<E> setFireballStrength(BiFunction<E, LivingEntity, Integer> func) {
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
        entity.sendAnimation(-1);
    }

    @Override
    protected void doDelayedAction(E entity) {
        super.doDelayedAction(entity);
        int fireballCooldown = this.fireballCooldown.apply(entity, this.target);
        if (shoot(entity, this.target)) BrainUtils.setForgettableMemory(entity, ArcticMemories.FIREBALL_COOLDOWN.get(), Unit.INSTANCE, fireballCooldown);
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        this.target = null;
    }

    protected boolean shoot(E entity, LivingEntity target) {
        Vec3d shootOrigin = entity.getEyePos().add(entity.getRotationVec(1.0f).multiply(entity.getWidth()));
        Vec3d dir = Vec3dUtils.direction(shootOrigin,target.getEyePos()).multiply(2);
        FireballEntity fireballEntity = new FireballEntity(entity.getWorld(), entity, dir, this.fireballStrength.apply(entity, target)) {
            @Override
            protected boolean canHit(Entity entity) {
                if (entity instanceof FireballEntity f && this.getOwner() != null && f.getOwner() != null && this.getOwner().getUuid().equals(f.getOwner().getUuid())) return false;
                if (this.getOwner() != null && this.getOwner().getUuid().equals(entity.getUuid())) return false;
                return super.canHit(entity);
            }
        };
        fireballEntity.setPosition(shootOrigin);
        entity.playSound(SoundEvents.ENTITY_GHAST_SHOOT);
        return entity.getWorld().spawnEntity(fireballEntity);
    }
}
