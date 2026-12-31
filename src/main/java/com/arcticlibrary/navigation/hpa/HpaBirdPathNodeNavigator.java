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
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

/** Replaces vanilla's A* navigator with 3D HPA* for flying entities. */
public class HpaBirdPathNodeNavigator extends PathNodeNavigator {
    private static final long GRAPH_LIFETIME_TICKS = 200;
    private static final int CLUSTER_CELLS = 8;
    private final HpaBirdPathNodeMaker maker;
    private final HPAStar3D hpa;
    private PathContext ctx;
    private MobEntity mob;
    private int lox, loy, loz, hix, hiy, hiz;
    private long graphBuiltAt;
    private BlockPos graphCenter;
    private int graphRange;

    public HpaBirdPathNodeNavigator(HpaBirdPathNodeMaker maker, int range) {
        super(maker, range);
        this.maker = maker;
        this.hpa = new HPAStar3D(new HPAStar3D.Grid() {
            @Override
            public boolean standable(int i, int j, int k) {
                int s = maker.getSpacing();
                int x = i * s, y = j * s, z = k * s;
                return inBounds(x, y, z) && maker.isFree(x, y, z);
            }

            @Override
            public void neighbors(HPAStar3D.Pos p, BiConsumer<HPAStar3D.Pos, Double> out) {
                int s = maker.getSpacing();
                maker.getCoarseSuccessors(new BlockPos(p.x() * s, p.y() * s, p.z() * s), (bp, cost) -> {
                    if (inBounds(bp.getX(), bp.getY(), bp.getZ())) {
                        out.accept(new HPAStar3D.Pos(
                                Math.floorDiv(bp.getX(), s), Math.floorDiv(bp.getY(), s), Math.floorDiv(bp.getZ(), s)), cost);
                    }
                });
            }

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
            BlockPos me = maker.toNodePos(mob.getX(), mob.getY(), mob.getZ());
            int r = Math.max(8, (int) followRange);

            // The graph only covers the bounds around the mob, so it has to be rebuilt once those move.
            long now = mob.getWorld().getTime();
            if (!me.equals(graphCenter) || r != graphRange || now - graphBuiltAt > GRAPH_LIFETIME_TICKS) {
                hpa.invalidateAll();
                graphBuiltAt = now;
                graphCenter = me;
                graphRange = r;
            }

            int bottom = ctx.getWorld().getBottomY();
            lox = me.getX() - r; hix = me.getX() + r;
            loz = me.getZ() - r; hiz = me.getZ() + r;
            loy = Math.max(bottom, me.getY() - r);
            hiy = Math.min(bottom + ctx.getWorld().getHeight() - 1, me.getY() + r);

            BlockPos target = positions.stream()
                    .min(Comparator.comparingDouble(p -> p.getSquaredDistance(me)))
                    .orElse(null);
            if (target == null) return null;

            // Targets out of range get clamped to the edge, so the mob still flies towards them.
            BlockPos goal = maker.toNodePos(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            BlockPos end = new BlockPos(
                    Math.clamp(goal.getX(), lox, hix),
                    Math.max(loy, Math.min(hiy, goal.getY())),
                    Math.clamp(goal.getZ(), loz, hiz));

            HPAStar3D.Pos s = snap(me.getX(), me.getY(), me.getZ());
            HPAStar3D.Pos g = snap(end.getX(), end.getY(), end.getZ());
            if (s == null || g == null) return null;

            List<HPAStar3D.Pos> coarse = hpa.findPath(s, g);
            if (coarse == null) return null;

            int sp = maker.getSpacing();
            List<BlockPos> pts = new ArrayList<>(coarse.size() + 1);
            pts.add(me);
            for (HPAStar3D.Pos p : coarse) pts.add(new BlockPos(p.x() * sp, p.y() * sp, p.z() * sp));
            if (maker.isFree(end.getX(), end.getY(), end.getZ()) && maker.lineFree(pts.getLast(), end)) pts.add(end);

            List<BlockPos> smooth = smooth(pts);

            List<PathNode> nodes = new ArrayList<>(smooth.size());
            for (BlockPos p : smooth) nodes.add(new PathNode(p.getX(), p.getY(), p.getZ()));

            BlockPos last = smooth.get(smooth.size() - 1);
            boolean reaches = Math.abs(last.getX() - goal.getX()) <= sp
                    && Math.abs(last.getY() - goal.getY()) <= sp
                    && Math.abs(last.getZ() - goal.getZ()) <= sp;

            return new Path(nodes, target, reaches);
        } finally {
            maker.clear();
        }
    }
    private boolean inBounds(int x, int y, int z) {
        return x >= lox && x <= hix && y >= loy && y <= hiy && z >= loz && z <= hiz;
    }
    @Nullable
    private HPAStar3D.Pos snap(int x, int y, int z) {
        int sp = maker.getSpacing();
        int i0 = Math.floorDiv(x, sp), j0 = Math.floorDiv(y, sp), k0 = Math.floorDiv(z, sp);
        HPAStar3D.Pos best = null;
        double bestD = Double.MAX_VALUE;
        for (int i = i0 - 1; i <= i0 + 2; i++)
            for (int j = j0 - 1; j <= j0 + 2; j++)
                for (int k = k0 - 1; k <= k0 + 2; k++) {
                    int bx = i * sp, by = j * sp, bz = k * sp;
                    if (!inBounds(bx, by, bz) || !maker.isFree(bx, by, bz)) continue;
                    double d = (bx - x) * (bx - x) + (by - y) * (by - y) + (bz - z) * (bz - z);
                    if (d < bestD) { bestD = d; best = new HPAStar3D.Pos(i, j, k); }
                }
        return best;
    }
    private List<BlockPos> smooth(List<BlockPos> pts) {
        List<BlockPos> out = new ArrayList<>();
        int i = 0;
        out.add(pts.getFirst());
        while (i < pts.size() - 1) {
            int j = pts.size() - 1;
            while (j > i + 1 && !maker.lineFree(pts.get(i), pts.get(j))) j--;
            out.add(pts.get(j));
            i = j;
        }
        return out;
    }
}