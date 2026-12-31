//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.navigation.hpa;

import java.util.*;
import java.util.function.BiConsumer;

public class HPAStar3D {

    public record Pos(int x, int y, int z) {}

    public interface Grid {
        boolean standable(int x, int y, int z);
        void neighbors(Pos p, BiConsumer<Pos, Double> out);
        double scale();
    }

    public record Result(List<Pos> path, double cost) {}
    private record Edge(Pos to, double cost) {}
    private record QItem(Pos p, double f) {}
    private interface Expand {
        void expand(Pos p, BiConsumer<Pos, Double> out);
    }

    private static final int SAMPLE = 4;
    private final int C;
    private final Grid grid;
    private final Map<Pos, List<Edge>> moveCache = new HashMap<>();
    private final Map<Pos, List<Edge>> edges = new HashMap<>();
    private final Map<Long, List<Pos>> clusterNodes = new HashMap<>();
    private final Set<String> bordersDone = new HashSet<>();
    private final Set<Long> clustersDone = new HashSet<>();
    public HPAStar3D(Grid grid, int clusterSize) {
        this.grid = grid;
        this.C = clusterSize;
    }

    public void invalidateAll() {
        moveCache.clear();
        edges.clear();
        clusterNodes.clear();
        bordersDone.clear();
        clustersDone.clear();
    }

    public List<Pos> findPath(Pos start, Pos goal) {
        int[] sc = cl(start), gc = cl(goal);

        if (Arrays.equals(sc, gc)) {
            Result direct = localAStar(start, goal, sc);
            if (direct != null) return direct.path();
        }

        ensureCluster(sc);
        ensureCluster(gc);

        Map<Pos, List<Edge>> temp = new HashMap<>();
        Map<Pos, Double> fromStart = dijkstra(start, sc);
        for (Pos n : clusterNodes.getOrDefault(key(sc), List.of())) {
            Double c = fromStart.get(n);
            if (c != null) temp.computeIfAbsent(start, k -> new ArrayList<>()).add(new Edge(n, c));
        }
        Map<Pos, Double> fromGoal = dijkstra(goal, gc);
        for (Pos n : clusterNodes.getOrDefault(key(gc), List.of())) {
            Double c = fromGoal.get(n);
            if (c != null) temp.computeIfAbsent(n, k -> new ArrayList<>()).add(new Edge(goal, c));
        }

        Result abs = search(start, goal, (p, out) -> {
            // Clusters between the start and goal are only built once the search gets to them.
            ensureCluster(cl(p));
            for (Edge e : edges.getOrDefault(p, List.of())) out.accept(e.to(), e.cost());
            for (Edge e : temp.getOrDefault(p, List.of())) out.accept(e.to(), e.cost());
        });
        if (abs == null) return null;

        List<Pos> hops = abs.path();
        List<Pos> full = new ArrayList<>();
        full.add(hops.get(0));
        for (int i = 0; i + 1 < hops.size(); i++) {
            Pos a = hops.get(i), b = hops.get(i + 1);
            if (!Arrays.equals(cl(a), cl(b))) {
                full.add(b);
            } else {
                Result seg = localAStar(a, b, cl(a));
                if (seg == null) return null;
                full.addAll(seg.path().subList(1, seg.path().size()));
            }
        }
        return full;
    }

    private int cc(int v) { return Math.floorDiv(v, C); }

    private int[] cl(Pos p) { return new int[]{cc(p.x()), cc(p.y()), cc(p.z())}; }

    private boolean inCluster(Pos p, int[] c) {
        return cc(p.x()) == c[0] && cc(p.y()) == c[1] && cc(p.z()) == c[2];
    }

    private static long key(int[] c) {
        return ((long) (c[0] & 0x1FFFFF) << 42) | ((long) (c[1] & 0x1FFFFF) << 21) | (c[2] & 0x1FFFFF);
    }

    private List<Edge> moves(Pos p) {
        return moveCache.computeIfAbsent(p, k -> {
            List<Edge> l = new ArrayList<>(6);
            grid.neighbors(k, (n, c) -> l.add(new Edge(n, c)));
            return l;
        });
    }

    private void registerNode(Pos p) {
        if (!edges.containsKey(p)) {
            edges.put(p, new ArrayList<>());
            clusterNodes.computeIfAbsent(key(cl(p)), k -> new ArrayList<>()).add(p);
        }
    }

    private void ensureCluster(int[] c) {
        if (!clustersDone.add(key(c))) return;

        for (int axis = 0; axis < 3; axis++) {
            ensureBorder(c, axis, +1);
            ensureBorder(c, axis, -1);
        }

        List<Pos> nodes = clusterNodes.getOrDefault(key(c), List.of());
        for (Pos a : nodes) {
            Map<Pos, Double> dist = dijkstra(a, c);
            for (Pos b : nodes) {
                if (a.equals(b)) continue;
                Double d = dist.get(b);
                if (d != null) edges.get(a).add(new Edge(b, d));
            }
        }
    }

    private void ensureBorder(int[] c, int axis, int sign) {
        int[] low = c.clone();
        if (sign < 0) low[axis] -= 1;
        if (!bordersDone.add(low[0] + "," + low[1] + "," + low[2] + "," + axis)) return;

        int u = (axis + 1) % 3, v = (axis + 2) % 3;
        int fixed = low[axis] * C + C - 1;

        for (int bu = 0; bu < C; bu += SAMPLE) {
            for (int bv = 0; bv < C; bv += SAMPLE) {
                Pos bestA = null, bestB = null;
                Edge bestE = null;
                int bestD = Integer.MAX_VALUE;

                for (int ou = bu; ou < Math.min(C, bu + SAMPLE); ou++) {
                    for (int ov = bv; ov < Math.min(C, bv + SAMPLE); ov++) {
                        int[] ca = new int[3];
                        ca[axis] = fixed;
                        ca[u] = low[u] * C + ou;
                        ca[v] = low[v] * C + ov;
                        Pos pa = new Pos(ca[0], ca[1], ca[2]);
                        if (!grid.standable(pa.x(), pa.y(), pa.z())) continue;

                        ca[axis]++;
                        Pos pb = new Pos(ca[0], ca[1], ca[2]);
                        Edge e = null;
                        for (Edge x : moves(pa)) if (x.to().equals(pb)) { e = x; break; }
                        if (e == null) continue;

                        int d = Math.abs(ou - (bu + SAMPLE / 2)) + Math.abs(ov - (bv + SAMPLE / 2));
                        if (d < bestD) { bestD = d; bestA = pa; bestB = pb; bestE = e; }
                    }
                }

                if (bestE != null) {
                    registerNode(bestA);
                    registerNode(bestB);
                    edges.get(bestA).add(bestE);
                    for (Edge r : moves(bestB)) {
                        if (r.to().equals(bestA)) { edges.get(bestB).add(r); break; }
                    }
                }
            }
        }
    }

    private Map<Pos, Double> dijkstra(Pos s, int[] c) {
        Map<Pos, Double> dist = new HashMap<>();
        Set<Pos> done = new HashSet<>();
        PriorityQueue<QItem> pq = new PriorityQueue<>(Comparator.comparingDouble(QItem::f));
        dist.put(s, 0.0);
        pq.add(new QItem(s, 0.0));
        while (!pq.isEmpty()) {
            Pos cur = pq.poll().p();
            if (!done.add(cur)) continue;
            double d = dist.get(cur);
            for (Edge e : moves(cur)) {
                Pos n = e.to();
                if (done.contains(n) || !inCluster(n, c)) continue;
                double nd = d + e.cost();
                if (nd < dist.getOrDefault(n, Double.MAX_VALUE)) {
                    dist.put(n, nd);
                    pq.add(new QItem(n, nd));
                }
            }
        }
        return dist;
    }

    private Result localAStar(Pos s, Pos g, int[] c) {
        return search(s, g, (p, out) -> {
            for (Edge e : moves(p)) if (inCluster(e.to(), c)) out.accept(e.to(), e.cost());
        });
    }

    private double h(Pos a, Pos b) {
        double dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return grid.scale() * Math.sqrt(dx * dx + dy * dy + dz * dz);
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
            ex.expand(cur, (n, cost) -> {
                if (closed.contains(n)) return;
                double ng = cg + cost;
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