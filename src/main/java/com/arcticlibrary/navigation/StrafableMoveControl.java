//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.navigation;

import com.arcticlibrary.entity.StrafingEntity;
import net.minecraft.block.BlockState;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.ai.brain.LookTarget;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;

public class StrafableMoveControl extends MoveControl {
    final StrafingEntity strafingEntity;
    public StrafableMoveControl(MobEntity entity) {
        super(entity);
        this.strafingEntity = (StrafingEntity) entity;
    }

    @Override
    public void tick() {
        if (this.state == MoveControl.State.MOVE_TO && strafingEntity.isStrafing()) {
            this.state = MoveControl.State.WAIT;
            double xDiff = this.targetX - this.entity.getX();
            double zDiff = this.targetZ - this.entity.getZ();
            double yDiff = this.targetY - this.entity.getY();
            double p = xDiff * xDiff + yDiff * yDiff + zDiff * zDiff;
            if (p < (double) 2.5000003E-7F) {
                this.entity.setForwardSpeed(0.0F);
                this.entity.setSidewaysSpeed(0.0F);
                return;
            }

            float n = (float) (MathHelper.atan2(zDiff, xDiff) * (double) (180F / (float) Math.PI)) - 90.0F;
            this.entity.setYaw(this.wrapDegrees(this.entity.getYaw(), n, 90.0F));

            LookTarget lookTarget = this.strafingEntity.getLookTarget();
            if (lookTarget != null) {
                this.entity.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, lookTarget.getPos());
            }
            float speed = (float) (this.speed * this.entity.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED));

            Vec3d direction = new Vec3d(
                    xDiff,
                    yDiff,
                    zDiff
            ).normalize();

            Vec3d forward = entity.getRotationVec(1.0F)
                    .multiply(1, 0, 1)
                    .normalize();
            Vec3d right = new Vec3d(-forward.z, 0, forward.x);

            double forwardMovement = direction.dotProduct(forward);
            double sidewaysMovement = -direction.dotProduct(right);
            this.entity.setForwardSpeed((float) (forwardMovement * speed));
            this.entity.setSidewaysSpeed((float) (sidewaysMovement * speed));

            BlockPos blockPos = this.entity.getBlockPos();
            BlockState blockState = this.entity.getWorld().getBlockState(blockPos);
            VoxelShape voxelShape = blockState.getCollisionShape(this.entity.getWorld(), blockPos);
            if (yDiff > (double) this.entity.getStepHeight() && xDiff * xDiff + zDiff * zDiff < (double) Math.max(1.0F, this.entity.getWidth()) || !voxelShape.isEmpty() && this.entity.getY() < voxelShape.getMax(Direction.Axis.Y) + (double) blockPos.getY() && !blockState.isIn(BlockTags.DOORS) && !blockState.isIn(BlockTags.FENCES)) {
                this.entity.getJumpControl().setActive();
                this.state = MoveControl.State.JUMPING;
            }
        } else super.tick();
    }
}
