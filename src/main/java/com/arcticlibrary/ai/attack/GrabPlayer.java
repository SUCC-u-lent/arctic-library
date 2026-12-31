//Human Made, AI Edited (1 created, 0 deleted, 12 modified)
package com.arcticlibrary.ai.attack;

import com.mojang.datafixers.util.*;
import com.arcticlibrary.ai.ArcticMemories;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import com.arcticlibrary.vehicle.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.world.ServerWorld;
import net.tslat.smartbrainlib.api.core.behaviour.DelayedBehaviour;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class GrabPlayer<E extends PathAwareEntity & CustomAnimatedEntity> extends DelayedBehaviour<E> {
    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(3)
                .hasMemory(MemoryModuleType.ATTACK_TARGET)
                .noMemory(ArcticMemories.HOLD_DURATION.get())
                .noMemory(ArcticMemories.GRAB_COOLDOWN.get());
    }

    boolean alwaysGrab = false;
    public GrabPlayer<E> setAlwaysGrab() {
        this.alwaysGrab = true;
        return this;
    }

    public GrabPlayer(int animTime) {
        super(animTime);
    }

    public GrabPlayer(int animTime, int totalTime) {
        super(animTime);
        this.runFor(e->totalTime);
    }

    LivingEntity target;

    @Override
    protected boolean shouldRun(ServerWorld world, E entity) {
        this.target = BrainUtils.getTargetOfEntity(entity);
        boolean isSmallEnough = this.alwaysGrab || (this.target != null && this.target.getBoundingBox().getAverageSideLength() < entity.getBoundingBox().getAverageSideLength() / 4);
        return this.target != null && isSmallEnough && entity.getPassengerList().isEmpty() && entity.getBoundingBox().expand(2).intersects(this.target.getBoundingBox());
    }

    @Override
    protected void start(E entity) {
        super.start(entity);
        entity.sendAnimation(2);
    }

    @Override
    protected void stop(E entity) {
        super.stop(entity);
        BrainUtils.clearMemory(entity, MemoryModuleType.LOOK_TARGET);
    }

    private void disableShield() {
        if (!(this.target instanceof PlayerEntity player)) return;
        ItemStack mainhand = this.target.getMainHandStack();
        ItemStack offhand = this.target.getOffHandStack();
        if (!mainhand.isEmpty() && mainhand.getItem() instanceof ShieldItem) {
            int durability = mainhand.getMaxDamage();
            this.target.damageShield((float) durability / 2);
            player.getItemCooldownManager().set(Items.SHIELD, 300);
            player.clearActiveItem();
            player.getWorld().sendEntityStatus(player, (byte)30);
        }
        else if (!offhand.isEmpty() && offhand.getItem() instanceof ShieldItem) {
            int durability = offhand.getMaxDamage();
            this.target.damageShield((float) durability / 2);
            player.getItemCooldownManager().set(Items.SHIELD, 300);
            player.clearActiveItem();
            player.getWorld().sendEntityStatus(player, (byte)30);
        }
    }

    @Override
    protected void doDelayedAction(E entity) {
        super.doDelayedAction(entity);
        if (this.target == null || this.target.isRemoved() || this.target.isDead() || this.target.getHealth() <= 0) return;
        if (this.target.isBlocking())
        {
            BrainUtils.setForgettableMemory(entity, ArcticMemories.GRAB_COOLDOWN.get(), Unit.INSTANCE, 150);
            BrainUtils.setForgettableMemory(entity, ArcticMemories.HOLD_DURATION.get(), Unit.INSTANCE, 60);
            disableShield();
            return;
        }

        if (this.target instanceof PlayerEntity player) PlayerDismountState.preventDismount(player);
        if (entity instanceof VehicleEntity vehicle) vehicle.setPassengerControl(this.target, false);
        this.target.startRiding(entity,true);
        BrainUtils.setForgettableMemory(entity, ArcticMemories.GRAB_COOLDOWN.get(), Unit.INSTANCE, 40);
        BrainUtils.setForgettableMemory(entity, ArcticMemories.HOLD_DURATION.get(), Unit.INSTANCE, 20);
    }
}
