//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import java.util.function.BiConsumer;

import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

public class HpaPathNodeMaker extends LandPathNodeMaker {
    private int spacing = 1;
    private boolean customSpacing = false;

    @Override
    public void init(ChunkCache cachedWorld, MobEntity entity) {
        super.init(cachedWorld, entity);
        if (!this.customSpacing) this.spacing = Math.max(1, MathHelper.ceil(entity.getWidth()));
    }
    public void setSpacing(int nodeSeparation) {
        this.spacing = Math.max(1, nodeSeparation);
        this.customSpacing = true;
    }
    public int getSpacing() {
        return spacing;
    }
    public void getCoarseSuccessors(BlockPos pos, BiConsumer<BlockPos, Double> out) {
        PathNode start = getNode(pos.getX(), pos.getY(), pos.getZ());
        for (Direction dir : Direction.Type.HORIZONTAL) {
            Walk w = walk(start, dir, spacing);
            if (w != null) out.accept(new BlockPos(w.end.x, w.end.y, w.end.z), w.cost);
        }
        for (Direction d1 : Direction.Type.HORIZONTAL) {
            Direction d2 = d1.rotateYClockwise();
            Walk a1 = walk(start, d1, spacing);
            Walk b1 = walk(start, d2, spacing);
            if (a1 == null || b1 == null) continue;
            Walk a2 = walk(a1.end, d2, spacing);
            Walk b2 = walk(b1.end, d1, spacing);
            if (a2 == null || b2 == null) continue;
            if (a2.end.x != b2.end.x || a2.end.y != b2.end.y || a2.end.z != b2.end.z) continue;

            double lCost = Math.min(a1.cost + a2.cost, b1.cost + b2.cost);
            out.accept(new BlockPos(a2.end.x, a2.end.y, a2.end.z), lCost * (Math.sqrt(2.0) / 2.0));
        }
    }

    private record Walk(PathNode end, double cost) {}
    @Nullable
    private Walk walk(PathNode from, Direction dir, int steps) {
        PathNode cur = from;
        double cost = 0;
        for (int i = 0; i < steps; i++) {
            PathNode next = fineStep(cur, dir);
            if (next == null) return null;
            double dx = next.x - cur.x, dy = next.y - cur.y, dz = next.z - cur.z;
            cost += Math.sqrt(dx * dx + dy * dy + dz * dz) + Math.max(0.0F, next.penalty);
            cur = next;
        }
        return new Walk(cur, cost);
    }
    @Nullable
    private PathNode fineStep(PathNode from, Direction dir) {
        PathNodeType fromType = getNodeType(from.x, from.y, from.z);
        PathNodeType aboveType = getNodeType(from.x, from.y + 1, from.z);

        int maxYStep = 0;
        if (entity.getPathfindingPenalty(aboveType) >= 0.0F && fromType != PathNodeType.STICKY_HONEY) {
            maxYStep = MathHelper.floor(Math.max(1.0F, entity.getStepHeight()));
        }
        double feetY = getFeetY(new BlockPos(from.x, from.y, from.z));

        PathNode next = getPathNode(from.x + dir.getOffsetX(), from.y, from.z + dir.getOffsetZ(),
                maxYStep, feetY, dir, fromType);
        if (next == null || next.penalty < 0.0F) return null;
        if (next.type == PathNodeType.WALKABLE_DOOR) return null;
        return next;
    }
}