//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.navigation;

import com.arcticlibrary.entity.RestrainableEntity;
import com.arcticlibrary.entity.FlyingEntity;
import net.minecraft.entity.ai.control.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.MathHelper;

public class HybridMoveControl extends FlightMoveControl {
    private final boolean noGravity;
    private final int maxPitchChange;
    private final double stopNodeDistance;
    // Distance to: 2.5000003E-7F

    public HybridMoveControl(MobEntity entity, int maxPitchChange, boolean noGravity, double stopNodeDistance) {
        super(entity, maxPitchChange, noGravity);
        this.noGravity = noGravity;
        this.maxPitchChange = maxPitchChange;
        this.stopNodeDistance = stopNodeDistance;
    }
    public HybridMoveControl(MobEntity entity, int maxPitchChange, boolean noGravity) {
        super(entity, maxPitchChange, noGravity);
        this.noGravity = noGravity;
        this.maxPitchChange = maxPitchChange;
        this.stopNodeDistance = 0.025;
    }

    @Override
    public void tick() {
        boolean flying = ((FlyingEntity)this.entity).isFlying();
        boolean canMove = !(this.entity instanceof RestrainableEntity e) || e.canMove();
        if (this.state == State.MOVE_TO && canMove) {
            this.state = State.WAIT;
            this.entity.setNoGravity(flying); // Else it walks through the air.
            double d = this.targetX - this.entity.getX();
            double e = this.targetY - this.entity.getY();
            double f = this.targetZ - this.entity.getZ();
            double g = d * d + e * e + f * f;
            double entityStopDistance = this.stopNodeDistance * Math.max(this.entity.getScale(),0.2);
            if (g < entityStopDistance) {
                this.entity.setUpwardSpeed(0.0F);
                this.entity.setForwardSpeed(0.0F);
                this.entity.setSidewaysSpeed(0.0F);
                return;
            }

            double j = Math.sqrt(d * d + f * f);
            float h = (float)(MathHelper.atan2(f, d) * (double)(180F / (float)Math.PI)) - 90.0F;
            // Straight above or below it there's no direction to look at, turning there makes it spin.
            double turnDistance = this.entity.getWidth() / 4;
            boolean canTurn = j > turnDistance;
            if (canTurn) this.entity.setYaw(this.wrapDegrees(this.entity.getYaw(), h, 90.0F));
            float i;
            if (!flying) {
                i = (float)(this.speed * this.entity.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED));
            } else {
                i = (float)(this.speed * this.entity.getAttributeValue(EntityAttributes.GENERIC_FLYING_SPEED));
            }

            this.entity.setMovementSpeed(i);
            if (canTurn) {
                this.entity.setForwardSpeed(i);
                this.entity.setSidewaysSpeed(0.0F);
            } else { // Slides the last bit without turning.
                float angle = (float) Math.toRadians(h - this.entity.getYaw());
                float slideSpeed = (float) (i * j / turnDistance);
                this.entity.setForwardSpeed(slideSpeed * MathHelper.cos(angle));
                this.entity.setSidewaysSpeed(-slideSpeed * MathHelper.sin(angle));
            }
            if (!flying) {
                this.entity.setUpwardSpeed(0.0F);
                // Big ones can just step over it.
                if (this.entity.horizontalCollision && this.entity.isOnGround() && this.entity.getStepHeight() < 1) this.entity.getJumpControl().setActive();
                return;
            }

            if (Math.abs(e) > (double)1.0E-5F || Math.abs(j) > (double)1.0E-5F) {
                float k = (float)(-(MathHelper.atan2(e, j) * (double)(180F / (float)Math.PI)));
                if (canTurn) this.entity.setPitch(this.wrapDegrees(this.entity.getPitch(), k, (float)this.maxPitchChange));
                this.entity.setUpwardSpeed(i * (float) MathHelper.clamp(e, -1, 1)); // Slows down for the last block, else it bobs up and down.
            }
        } else {
            this.entity.setNoGravity(this.noGravity && flying);

            this.entity.setUpwardSpeed(0.0F);
            this.entity.setForwardSpeed(0.0F);
            this.entity.setSidewaysSpeed(0.0F);
        }
    }
}
