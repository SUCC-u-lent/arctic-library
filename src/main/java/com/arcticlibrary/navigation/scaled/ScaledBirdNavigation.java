//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.scaled;

import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public class ScaledBirdNavigation extends BirdNavigation {
    final int separation;
    final int rangeBonus;
    final int nodeProximityBonus;
    // Set while the super constructor is running, so don't give this a default value.
    private ScaledPathNodeNavigator scaledNavigator;

    public ScaledBirdNavigation(MobEntity mobEntity, World world) {
        this(mobEntity, world, 1);
    }

    public ScaledBirdNavigation(MobEntity mobEntity, World world, int separation) {
        this(mobEntity, world, separation, separation);
    }
    public ScaledBirdNavigation(MobEntity mobEntity, World world, int separation, int rangeBonus) {
        this(mobEntity, world, separation, rangeBonus, 4);
    }
    public ScaledBirdNavigation(MobEntity mobEntity, World world, int separation, int rangeBonus, int nodeProximityBonus) {
        super(mobEntity, world);
        this.separation = separation;
        this.rangeBonus = rangeBonus;
        this.nodeProximityBonus = nodeProximityBonus;
        // The node maker gets created by the super constructor, before the values above are set.
        ((ScaledBirdPathNodeMaker) this.nodeMaker).setSeparation(separation);
        this.scaledNavigator.followRangeMultiplier = rangeBonus;
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        return createScaledNavigator(new ScaledBirdPathNodeMaker(separation), range);
    }
    protected PathNodeNavigator createScaledNavigator(ScaledBirdPathNodeMaker maker, int range) {
        this.nodeMaker = maker;
        this.scaledNavigator = new ScaledPathNodeNavigator(maker, range, rangeBonus);
        return this.scaledNavigator;
    }

    @Override protected void continueFollowingPath() {
        Vec3d vec3d = this.getPos();
        this.nodeReachProximity = this.getHorizontalReach();
        if (this.currentPath == null) return;
        // Has to be the same position the entity moves to, wide entities can miss the node otherwise.
        Vec3d nodePos = this.currentPath.getNodePosition(this.entity);
        double d = Math.abs(this.entity.getX() - nodePos.x);
        double e = Math.abs(this.entity.getY() - nodePos.y);
        double f = Math.abs(this.entity.getZ() - nodePos.z);
        boolean bl = d < (double)this.nodeReachProximity && f < (double)this.nodeReachProximity && e < this.getVerticalReach();
        if (bl || this.canJumpToNext(this.currentPath.getCurrentNode().type) && this.shouldJumpToNextNode(vec3d)) {
            this.currentPath.next();
        }

        this.checkTimeouts(vec3d);
    }
    /** How close it has to be to a node to go to the next one. */
    protected float getHorizontalReach() {
        return (this.entity.getWidth() > 0.75F ? this.entity.getWidth() / 2.0F : 0.75F - this.entity.getWidth() / 2.0F) * this.nodeProximityBonus;
    }
    protected double getVerticalReach() {
        return this.nodeProximityBonus;
    }
    private boolean shouldJumpToNextNode(Vec3d currentPos) {
        if (this.currentPath == null) return false;
        if (this.currentPath.getCurrentNodeIndex() + 1 >= this.currentPath.getLength()) {
            return false;
        } else {
            Vec3d vec3d = Vec3d.ofBottomCenter(this.currentPath.getCurrentNodePos());
            if (!currentPos.isInRange(vec3d, (double)2.0F)) {
                return false;
            } else if (this.canPathDirectlyThrough(currentPos, this.currentPath.getNodePosition(this.entity))) {
                return true;
            } else {
                Vec3d vec3d2 = Vec3d.ofBottomCenter(this.currentPath.getNodePos(this.currentPath.getCurrentNodeIndex() + 1));
                Vec3d vec3d3 = vec3d.subtract(currentPos);
                Vec3d vec3d4 = vec3d2.subtract(currentPos);
                double d = vec3d3.lengthSquared();
                double e = vec3d4.lengthSquared();
                boolean bl = e < d;
                boolean bl2 = d < (double)0.5F;
                if (!bl && !bl2) {
                    return false;
                } else {
                    Vec3d vec3d5 = vec3d3.normalize();
                    Vec3d vec3d6 = vec3d4.normalize();
                    return vec3d6.dotProduct(vec3d5) < (double)0.0F;
                }
            }
        }
    }
}
