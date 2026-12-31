//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.ai.movement;

import com.mojang.datafixers.util.Pair;
import com.arcticlibrary.animation.CustomAnimatedEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;

import java.util.List;

public class DashTowardsAttackTarget<E extends LivingEntity & CustomAnimatedEntity> extends ExtendedBehaviour<E> {
    private static final double JUMP_HEIGHT = 0.6; // Blocks, gets multiplied by the scale.

    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryModuleState>> getMemoryRequirements() {
        return MemoryTest.builder(1)
                .hasMemory(MemoryModuleType.ATTACK_TARGET);
    }
    int leapTime, landingTime;
    String animationTerm;
    boolean breakObstructions;
    public DashTowardsAttackTarget(String animationTerm, int leapTime, int landingTime, int runTime) {
        super();
        runFor(e->runTime);
        this.animationTerm = animationTerm;
        this.leapTime = leapTime;
        this.landingTime = landingTime;
    }
    public DashTowardsAttackTarget(String animationTerm, int leapTime, int landingTime, int runTime, boolean breakObstructions) {
        this(animationTerm, leapTime, landingTime, runTime);
        this.breakObstructions = breakObstructions;
    }

    Vec3d startPosition, targetPosition;
    int leapStartTime, landingStartTime;
    @Override protected boolean shouldRun(ServerWorld world, E entity) {
        LivingEntity target = BrainUtils.getTargetOfEntity(entity);
        if (target != null && target.isAlive() && target.isPartOfGame() && entity.canTarget(target))
        {
            this.targetPosition = target.getPos();
            return true;
        }
        return false;
    }

    @Override protected void start(E entity) {
        super.start(entity);
        entity.sendAnimation(this.animationTerm);
        this.leapStartTime = entity.age + this.leapTime;
        this.landingStartTime = entity.age + this.landingTime;
        this.startPosition = null;
    }

    // It stops after one tick without this, runFor ends it.
    @Override protected boolean shouldKeepRunning(E entity) {
        if (this.breakObstructions && entity.horizontalCollision) {
            Box breakBox = entity.getBoundingBox().expand(entity.getScale(), 0, entity.getScale());
            Iterable<VoxelShape> blocks = entity.getWorld().getBlockCollisions(entity, breakBox);
            for (VoxelShape shape : blocks) {
                BlockPos blockPos = BlockPos.ofFloored(shape.getBoundingBox().getCenter());
                BlockState blockState = entity.getWorld().getBlockState(blockPos);
                if (blockState.getHardness(entity.getWorld(), blockPos) < 0) continue;
                if (!entity.getWorld().getFluidState(blockPos).isEmpty()) continue;
                entity.getWorld().breakBlock(blockPos, false, entity);
            }
        }
        return true;
    }

    @Override
    protected void tick(E entity) {
        super.tick(entity);
        BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET); // Cant walk while dashing.
        if (entity.age < this.leapStartTime || entity.age > this.landingStartTime) return;
        if (entity.age == this.landingStartTime) {
            entity.setVelocity(Vec3d.ZERO); // Else it keeps sliding.
            return;
        }
        if (this.startPosition == null) this.startPosition = entity.getPos();
        Vec3d direction = this.targetPosition.subtract(this.startPosition);
        entity.setYaw((float) Math.toDegrees(MathHelper.atan2(direction.z, direction.x)) - 90);
        // The whole distance spread over the dash, so it always lands where the target was.
        int dashTime = this.landingStartTime - this.leapStartTime;
        double progress = (entity.age - this.leapStartTime + 0.5) / dashTime;
        // Up in the first half and back down in the second, gets it over small bumps.
        double upwardSpeed = 4 * JUMP_HEIGHT * entity.getScale() / dashTime * (1 - 2 * progress);
        entity.setVelocity(direction.multiply(1.0 / dashTime).add(0, upwardSpeed, 0));
    }
}
