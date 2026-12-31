//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

public class PathAwareFlyingEntity extends PathAwareEntity {

	protected PathAwareFlyingEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
		super(entityType, world);
	}

	protected void fall(double fallDistance, boolean onGround, BlockState landedState, BlockPos landedPosition) {
	}
	public void travel(Vec3d movementInput) {
		if (this.isLogicalSideForUpdatingMovement()) {
			if (this.isTouchingWater()) {
				this.updateVelocity(0.02F, movementInput);
				this.move(MovementType.SELF, this.getVelocity());
				this.setVelocity(this.getVelocity().multiply((double)0.8F));
			} else if (this.isInLava()) {
				this.updateVelocity(0.02F, movementInput);
				this.move(MovementType.SELF, this.getVelocity());
				this.setVelocity(this.getVelocity().multiply((double)0.5F));
			} else {
				float f = 0.91F;
				if (this.isOnGround()) {
					f = this.getWorld().getBlockState(this.getVelocityAffectingPos()).getBlock().getSlipperiness() * 0.91F;
				}

				float g = 0.16277137F / (f * f * f);
				f = 0.91F;
				if (this.isOnGround()) {
					f = this.getWorld().getBlockState(this.getVelocityAffectingPos()).getBlock().getSlipperiness() * 0.91F;
				}

				this.updateVelocity(this.isOnGround() ? 0.1F * g : 0.02F, movementInput);
				this.move(MovementType.SELF, this.getVelocity());
				this.setVelocity(this.getVelocity().multiply((double)f));
			}
		}

		this.updateLimbs(false);
	}
	public boolean isClimbing() {
		return false;
	}
}