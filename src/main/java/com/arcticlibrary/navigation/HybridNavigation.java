//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.navigation;

import com.arcticlibrary.entity.FlyingEntity;
import com.arcticlibrary.navigation.scaled.ScaledBirdNavigation;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

public class HybridNavigation extends ScaledBirdNavigation {
    final int separation, followRangeBonus;

    public HybridNavigation(MobEntity mobEntity, World world) {
        this(mobEntity, world, 1);
    }

    public HybridNavigation(MobEntity mobEntity, World world, int separation) {
        this(mobEntity, world, separation, separation);
    }

    public HybridNavigation(MobEntity mobEntity, World world, int separation, int rangeBonus) {
        this(mobEntity, world, separation, rangeBonus, 1);
    }

    public HybridNavigation(MobEntity mobEntity, World world, int separation, int rangeBonus, int nodeProximityBonus) {
        super(mobEntity, world, separation, rangeBonus, nodeProximityBonus);
        this.separation = separation;
        this.followRangeBonus = rangeBonus;
    }


    /** If true its paths can go straight through anything it's able to break. Only while walking, and something else has to do the breaking. */
    public HybridNavigation setCanSmashThrough(boolean canSmashThrough) {
        ((HybridPathNodeMaker) this.nodeMaker).setCanSmashThrough(canSmashThrough);
        return this;
    }

    /** If true it only flies when the ground is too far down to step to, and avoids taking off. Not for ones that are always flying. */
    public HybridNavigation setPrefersWalking(boolean prefersWalking) {
        ((HybridPathNodeMaker) this.nodeMaker).setPrefersWalking(prefersWalking);
        return this;
    }

    @Override
    public void tick() {
        // Else it keeps following its old path, and that decides if it flies instead of the rider.
        if (this.entity.getControllingPassenger() instanceof PlayerEntity) {
            this.stop();
            return;
        }
        super.tick();
        var entity = (MobEntity & FlyingEntity) this.entity; // Throws an error if invalid but thats intentional.
        if (this.currentPath != null) {
            int currentNodeIndex = this.currentPath.getCurrentNodeIndex() - 1;
            int nextNodeIndex = this.currentPath.getCurrentNodeIndex();
            PathNode currentNode = isInBounds(this.currentPath, currentNodeIndex) ? this.currentPath.getNode(currentNodeIndex) : this.currentPath.getNode(0);
            PathNode nextNode = isInBounds(this.currentPath, nextNodeIndex) ? this.currentPath.getNode(nextNodeIndex) : null;
            boolean isCurrentFlying = isFlyingNode(currentNode) && !entity.isGrounded();
            boolean isNextFlying = nextNode != null && isFlyingNode(nextNode);
            if (!isCurrentFlying && isNextFlying && !entity.isFlying()) entity.setFlying(true);
            else if (!isCurrentFlying && !isNextFlying && entity.isFlying()) entity.setFlying(false);
        }
    }

    /** While it's falling a path would start in the air, so it waits until it has landed. */
    @Override
    protected boolean isAtValidPosition() {
        return super.isAtValidPosition() && (((FlyingEntity) this.entity).isFlying() || ((FlyingEntity) this.entity).isGrounded());
    }

    // Wide ones have to follow the path closely, cutting a corner gets them stuck on it.
    @Override
    protected float getHorizontalReach() {
        return this.entity.getWidth() > 2 ? this.entity.getWidth() / 4 : super.getHorizontalReach();
    }
    /** While walking it can be standing on something higher than the node. */
    @Override
    protected double getVerticalReach() {
        return ((FlyingEntity) this.entity).isFlying() ? super.getVerticalReach() : Math.max(1, this.entity.getStepHeight()) + 0.1;
    }
    @Override
    public boolean canJumpToNext(PathNodeType nodeType) {
        return this.entity.getWidth() <= 2 && super.canJumpToNext(nodeType);
    }

    boolean isInBounds(@NotNull Path path, int currentNodeIndex) {
        return currentNodeIndex >= 0 && currentNodeIndex < path.getLength();
    }
    boolean isFlyingNode(PathNode node) {
        return node.type == PathNodeType.OPEN;
    }

    @Override
    public float getNodeReachProximity() {
        return super.getNodeReachProximity();
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        return createScaledNavigator(new HybridPathNodeMaker(separation), range);
    }
}
