//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.navigation.scaled;

import com.arcticlibrary.mixin.navigation.PathAccessor;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ScaledNavigation extends MobNavigation {
    private static final int MAX_NODE_DISTANCE = 7;
    private static final float REACH = 0.4f;
    final int separation, followRangeBonus;

    public ScaledNavigation(MobEntity mobEntity, World world) {
        this(mobEntity, world, -1);
    }

    public ScaledNavigation(MobEntity mobEntity, World world, int separation) {
        this(mobEntity, world, separation, separation);
    }

    public ScaledNavigation(MobEntity mobEntity, World world, int separation, int followRangeBonus) {
        super(mobEntity, world);
        this.separation = separation;
        this.followRangeBonus = followRangeBonus;
    }

    @Override
    protected PathNodeNavigator createPathNodeNavigator(int range) {
        this.nodeMaker = new ScaledLandPathNodeMaker(separation);
        return new ScaledPathNodeNavigator(this.nodeMaker, range, followRangeBonus);
    }

    @Override
    protected @Nullable Path findPathToAny(Set<BlockPos> positions, int range, boolean useHeadPos, int distance, float followRange) {
        Path path = super.findPathToAny(positions, range, useHeadPos, distance, followRange);
        // It's still the current one if the target didn't change, that one is already done.
        if (path != null && path != this.currentPath && this.entity.getWidth() > 1) this.removeUnneededNodes(((PathAccessor) path).arctic$getNodes());
        return path;
    }

    /** There's a node on every block, wide mobs only need the ones where they have to turn. */
    private void removeUnneededNodes(List<PathNode> nodes) {
        List<PathNode> needed = new ArrayList<>();
        for (int i = 0; i < nodes.size(); ) {
            needed.add(nodes.get(i));
            int next = i + 1;
            while (next + 1 < nodes.size() && next - i < MAX_NODE_DISTANCE && this.canWalkStraight(nodes.get(i), nodes.get(next + 1))) next++;
            i = next;
        }
        if (needed.size() == nodes.size()) return;
        nodes.clear();
        nodes.addAll(needed);
    }

    private boolean canWalkStraight(PathNode from, PathNode to) {
        double x = to.x - from.x, z = to.z - from.z;
        int samples = Math.max(1, MathHelper.ceil(Math.sqrt(x * x + z * z) * 2));
        int y = from.y;
        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            double sampleX = from.x + 0.5 + x * t, sampleZ = from.z + 0.5 + z * t;
            Integer ground = this.findGround(MathHelper.floor(sampleX), y, MathHelper.floor(sampleZ));
            if (ground == null || !ScaledLandPathNodeMaker.fits(this.entity, sampleX, ground, sampleZ)) return false;
            y = ground;
        }
        return y == to.y;
    }

    /** Where it can walk in this column, at most one block up or down. */
    private @Nullable Integer findGround(int x, int y, int z) {
        for (int offset : new int[] {0, 1, -1}) {
            PathNodeType type = LandPathNodeMaker.getLandNodeType(this.entity, new BlockPos(x, y + offset, z));
            if (type == PathNodeType.WALKABLE) return y + offset;
            if (type != PathNodeType.OPEN && type != PathNodeType.BLOCKED) return null; // Water, danger, doors, ... keep the exact path there.
        }
        return null;
    }

    @Override
    protected void continueFollowingPath() {
        if (this.entity.getWidth() <= 1) {
            super.continueFollowingPath();
            return;
        }
        // The first node is where it already is, the others have to be exact or it cuts corners and gets stuck on them.
        this.nodeReachProximity = this.currentPath.getCurrentNodeIndex() == 0 ? this.entity.getWidth() / 2 : Math.max(REACH, this.entity.getWidth() / 5);
        BlockPos node = this.currentPath.getCurrentNodePos();
        double x = Math.abs(this.entity.getX() - node.getX() - 0.5), z = Math.abs(this.entity.getZ() - node.getZ() - 0.5);
        // Can still be standing on the block next to the node.
        double height = Math.max(1, this.entity.getStepHeight()) + 0.1;
        if (x < this.nodeReachProximity && z < this.nodeReachProximity && Math.abs(this.entity.getY() - node.getY()) < height) this.currentPath.next();
        this.checkTimeouts(this.getPos());
    }
}
