//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathContext;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

public class HpaPathNodeNavigator extends PathNodeNavigator {

    private static final long GRAPH_LIFETIME_TICKS = 200;
    private static final int CLUSTER_CELLS = 8;

    private final HpaPathNodeMaker maker;
    private final HPAStar hpa;

    private PathContext ctx;
    private MobEntity mob;
    private long graphBuiltAt = Long.MIN_VALUE;

    public HpaPathNodeNavigator(HpaPathNodeMaker maker, int range) {
        super(maker, range);
        this.maker = maker;
        this.hpa = new HPAStar(new HPAStar.Grid() {
            @Override
            public boolean standable(int i, int y, int j) {
                int s = maker.getSpacing();
                return standableBlock(i * s, y, j * s);
            }

            @Override
            public void neighbors(HPAStar.Pos p, BiConsumer<HPAStar.Pos, Double> out) {
                int s = maker.getSpacing();
                maker.getCoarseSuccessors(new BlockPos(p.x() * s, p.y(), p.z() * s), (bp, cost) ->
                        out.accept(new HPAStar.Pos(Math.floorDiv(bp.getX(), s), bp.getY(), Math.floorDiv(bp.getZ(), s)), cost));
            }

            @Override
            public int minY() { return ctx.getWorld().getBottomY(); }

            @Override
            public int maxY() { return ctx.getWorld().getBottomY() + ctx.getWorld().getHeight(); }

            @Override
            public double scale() { return maker.getSpacing(); }
        }, CLUSTER_CELLS);
    }
    @Nullable
    @Override
    public Path findPathToAny(ChunkCache world, MobEntity mob, Set<BlockPos> positions,
                              float followRange, int distance, float rangeMultiplier) {
        this.mob = mob;
        maker.init(world, mob);
        this.ctx = new PathContext(world, mob);
        try {
            long now = mob.getWorld().getTime();
            if (now - graphBuiltAt > GRAPH_LIFETIME_TICKS) {
                hpa.invalidateAll();
                graphBuiltAt = now;
            }

            PathNode startNode = maker.getStart();
            BlockPos target = positions.stream()
                    .min(Comparator.comparingDouble(p -> p.getSquaredDistance(startNode.x, startNode.y, startNode.z)))
                    .orElse(null);
            if (target == null) return null;

            HPAStar.Pos s = snap(startNode.x, startNode.y, startNode.z);
            HPAStar.Pos g = snap(target.getX(), target.getY(), target.getZ());
            if (s == null || g == null) return null;

            List<HPAStar.Pos> coarse = hpa.findPath(s, g);
            if (coarse == null) return null;

            int sp = maker.getSpacing();
            List<PathNode> nodes = new ArrayList<>(coarse.size() + 1);
            nodes.add(startNode);
            for (HPAStar.Pos p : coarse) {
                int x = p.x() * sp, z = p.z() * sp;
                if (nodes.size() == 1 && x == startNode.x && p.y() == startNode.y && z == startNode.z) continue;
                nodes.add(new PathNode(x, p.y(), z));
            }

            PathNode last = nodes.get(nodes.size() - 1);
            boolean reaches = Math.abs(last.x - target.getX()) <= sp
                    && Math.abs(last.z - target.getZ()) <= sp
                    && Math.abs(last.y - target.getY()) <= 2;
            return new Path(nodes, target, reaches);
        } finally {
            maker.clear();
        }
    }
    @Nullable
    private HPAStar.Pos snap(int x, int y, int z) {
        int sp = maker.getSpacing();
        int i0 = Math.floorDiv(x, sp), j0 = Math.floorDiv(z, sp);
        HPAStar.Pos best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = i0 - 1; i <= i0 + 2; i++)
            for (int j = j0 - 1; j <= j0 + 2; j++)
                for (int dy = 1; dy >= -3; dy--) {
                    int bx = i * sp, by = y + dy, bz = j * sp;
                    if (!standableBlock(bx, by, bz)) continue;
                    double d = (bx - x) * (bx - x) + (by - y) * (by - y) + (bz - z) * (bz - z);
                    if (d < bestD) { bestD = d; best = new HPAStar.Pos(i, by, j); }
                }
        return best;
    }

    private boolean standableBlock(int x, int y, int z) {
        BlockView w = ctx.getWorld();
        BlockPos.Mutable m = new BlockPos.Mutable(x, y - 1, z);
        if (w.getBlockState(m).isAir()) return false;
        m.setY(y);
        if (!w.getBlockState(m).getCollisionShape(w, m).isEmpty()) return false;
        PathNodeType t = maker.getNodeType(ctx, x, y, z, mob);
        return t != PathNodeType.OPEN && t != PathNodeType.BLOCKED
                && mob.getPathfindingPenalty(t) >= 0.0F;
    }
}