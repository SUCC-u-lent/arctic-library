//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.World;

public class HpaNavigation extends BirdNavigation {
    public HpaNavigation(MobEntity entity, World world) {
        super(entity, world);
    }
    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        this.nodeMaker = new HpaBirdPathNodeMaker();
        return new HpaPathNodeNavigator((HpaBirdPathNodeMaker) this.nodeMaker, range);
    }
}