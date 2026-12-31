//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import java.util.*;
import java.util.function.BiConsumer;

public class HPAStar {

    public record Pos(int x, int y, int z) {}

    public interface Grid {
        boolean standable(int x, int y, int z);
        void neighbors(Pos p, BiConsumer<Pos, Double> out);
        int minY();
        int maxY();
        double scale();
    }

    public record Result(List<Pos> path, double cost) {}

    private record Edge(Pos to, double cost) {}

    private record Link(Pos a, Edge e) {}

    private record QItem(Pos p, double f) {}

    private interface Expand {
        void expand(Pos p, BiConsumer<Pos, Double> out);
    }

    private final int C; // cluster size in coarse cells
    private final Grid grid;
    private final Map<Pos, List<Edge>> edges = new HashMap<>();
    private final Map<Long, List<Pos>> clusterNodes = new HashMap<>();
    private final Set<String> bordersDone = new HashSet<>();
    private final Set<Long> clustersDone = new HashSet<>();

    public HPAStar(Grid grid, int clusterSize) {
        this.grid = grid;
        this.C = clusterSize;
    }

    public void invalidateAll() {
        edges.clear();
        clusterNodes.clear();
        bordersDone.clear();
        clustersDone.clear();
    }

    /** Path between two standable coarse cells, or null. */
    public List<Pos> findPath(Pos start, Pos goal) {
        int scx = cx(start), scz = cz(start), gcx = cx(goal), gcz = cz(goal);

        if (scx == gcx && scz == gcz) {
            Result direct = localAStar(start, goal, scx, scz);
            if (direct != null) return direct.path();
        }

        ensureCluster(scx, scz);
        ensureCluster(gcx, gcz);

        Map<Pos, List<Edge>> temp = new HashMap<>();
        for (Pos n : clusterNodes.getOrDefault(key(scx, scz), List.of())) {
            Result r = localAStar(start, n, scx, scz);
            if (r != null) temp.computeIfAbsent(start, k -> new ArrayList<>()).add(new Edge(n, r.cost()));
        }
        for (Pos n : clusterNodes.getOrDefault(key(gcx, gcz), List.of())) {
            Result r = localAStar(n, goal, gcx, gcz);
            if (r != null) temp.computeIfAbsent(n, k -> new ArrayList<>()).add(new Edge(goal, r.cost()));
        }

        Result abs = search(start, goal, (p, out) -> {
            for (Edge e : edges.getOrDefault(p, List.of())) out.accept(e.to(), e.cost());
            for (Edge e : temp.getOrDefault(p, List.of())) out.accept(e.to(), e.cost());
        });
        if (abs == null) return null;

        List<Pos> hops = abs.path();
        List<Pos> full = new ArrayList<>();
        full.add(hops.get(0));
        for (int i = 0; i + 1 < hops.size(); i++) {
            Pos a = hops.get(i), b = hops.get(i + 1);
            if (cx(a) != cx(b) || cz(a) != cz(b)) {
                full.add(b);
            } else {
                Result seg = localAStar(a, b, cx(a), cz(a));
                if (seg == null) return null;
                full.addAll(seg.path().subList(1, seg.path().size()));
            }
        }
        return full;
    }
    private int cx(Pos p) { return Math.floorDiv(p.x(), C); }
    private int cz(Pos p) { return Math.floorDiv(p.z(), C); }
    private static long key(int cx, int cz) { return ((long) cx << 32) | (cz & 0xffffffffL); }
    private List<Edge> expand(Pos p) {
        List<Edge> list = new ArrayList<>(8);
        grid.neighbors(p, (n, c) -> list.add(new Edge(n, c)));
        return list;
    }

    private void registerNode(Pos p) {
        if (!edges.containsKey(p)) {
            edges.put(p, new ArrayList<>());
            clusterNodes.computeIfAbsent(key(cx(p), cz(p)), k -> new ArrayList<>()).add(p);
        }
    }

    private void ensureCluster(int cx, int cz) {
        if (!clustersDone.add(key(cx, cz))) return;

        ensureBorder(cx, cz, cx + 1, cz);
        ensureBorder(cx, cz, cx - 1, cz);
        ensureBorder(cx, cz, cx, cz + 1);
        ensureBorder(cx, cz, cx, cz - 1);

        List<Pos> nodes = clusterNodes.getOrDefault(key(cx, cz), List.of());
        for (Pos a : nodes) {
            for (Pos b : nodes) {
                if (a.equals(b)) continue;
                Result r = localAStar(a, b, cx, cz);
                if (r != null) edges.get(a).add(new Edge(b, r.cost()));
            }
        }
    }

    private void ensureBorder(int cx, int cz, int nx, int nz) {
        int lcx = Math.min(cx, nx), lcz = Math.min(cz, nz);
        boolean horiz = nx != cx;
        if (!bordersDone.add(lcx + "," + lcz + "," + horiz)) return;

        for (int y = grid.minY(); y <= grid.maxY(); y++) {
            List<Link> run = new ArrayList<>();
            for (int t = 0; t < C; t++) {
                Pos a = horiz ? new Pos(lcx * C + C - 1, y, lcz * C + t)
                              : new Pos(lcx * C + t, y, lcz * C + C - 1);
                Edge cross = null;
                if (grid.standable(a.x(), a.y(), a.z())) {
                    for (Edge e : expand(a)) {
                        Pos n = e.to();
                        boolean across = horiz ? (n.x() == a.x() + 1 && n.z() == a.z())
                                               : (n.z() == a.z() + 1 && n.x() == a.x());
                        if (across) { cross = e; break; }
                    }
                }
                if (cross != null) run.add(new Link(a, cross)); else flushRun(run);
            }
            flushRun(run);
        }
    }

    private void flushRun(List<Link> run) {
        if (run.isEmpty()) return;
        Link mid = run.get(run.size() / 2);
        Pos a = mid.a(), b = mid.e().to();
        registerNode(a);
        registerNode(b);
        edges.get(a).add(mid.e());
        for (Edge r : expand(b)) {
            if (r.to().equals(a)) { edges.get(b).add(r); break; }
        }
        run.clear();
    }

    private Result localAStar(Pos s, Pos g, int cx, int cz) {
        return search(s, g, (p, out) -> grid.neighbors(p, (n, c) -> {
            if (cx(n) == cx && cz(n) == cz) out.accept(n, c);
        }));
    }

    private double h(Pos a, Pos b) {
        double s = grid.scale();
        double dx = (a.x() - b.x()) * s, dy = a.y() - b.y(), dz = (a.z() - b.z()) * s;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private Result search(Pos s, Pos g, Expand ex) {
        Map<Pos, Double> gs = new HashMap<>();
        Map<Pos, Pos> from = new HashMap<>();
        Set<Pos> closed = new HashSet<>();
        PriorityQueue<QItem> open = new PriorityQueue<>(Comparator.comparingDouble(QItem::f));

        gs.put(s, 0.0);
        open.add(new QItem(s, h(s, g)));

        while (!open.isEmpty()) {
            Pos cur = open.poll().p();
            if (!closed.add(cur)) continue;
            double cg = gs.get(cur);
            if (cur.equals(g)) {
                LinkedList<Pos> path = new LinkedList<>();
                for (Pos p = g; p != null; p = from.get(p)) path.addFirst(p);
                return new Result(path, cg);
            }
            ex.expand(cur, (n, c) -> {
                if (closed.contains(n)) return;
                double ng = cg + c;
                if (ng < gs.getOrDefault(n, Double.MAX_VALUE)) {
                    gs.put(n, ng);
                    from.put(n, cur);
                    open.add(new QItem(n, ng + h(n, g)));
                }
            });
        }
        return null;
    }
}