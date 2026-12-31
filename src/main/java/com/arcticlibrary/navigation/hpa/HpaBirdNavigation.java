//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class HpaBirdNavigation extends BirdNavigation {
    public HpaBirdNavigation(MobEntity entity, World world) {
        super(entity, world);
    }
    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        this.nodeMaker = new HpaBirdPathNodeMaker();
        return new HpaBirdPathNodeNavigator((HpaBirdPathNodeMaker) this.nodeMaker, range);
    }
    @Override
    protected void continueFollowingPath() {
        if (this.currentPath == null) return;
        Vec3d pos = this.getPos();
        // Vanilla measures from the node's corner, which wide entities can circle forever without reaching.
        this.nodeReachProximity = Math.max(1.0F, this.entity.getWidth());
        if (pos.isInRange(this.currentPath.getNodePosition(this.entity), this.nodeReachProximity)) this.currentPath.next();
        this.checkTimeouts(pos);
    }
}