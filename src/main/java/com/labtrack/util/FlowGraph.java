package com.labtrack.util;

import java.util.ArrayList;
import java.util.List;

public final class FlowGraph {
    public static final class Edge {
        public final int from;
        public final int to;
        public final int cap;
        public final long cost;
        private int flow;
        private Edge reverse;

        private Edge(int from, int to, int cap, long cost) {
            this.from = from;
            this.to = to;
            this.cap = cap;
            this.cost = cost;
        }

        public int flow() { return flow; }

        public int residual() { return cap - flow; }

        public Edge reverse() { return reverse; }
    }

    private final List<List<Edge>> adj = new ArrayList<>();
    private final List<Edge> forward = new ArrayList<>();

    public FlowGraph(int vertices) {
        for (int i = 0; i < vertices; i++) {
            adj.add(new ArrayList<>());
        }
    }

    public int vertices() {
        return adj.size();
    }

    public List<Edge> out(int u) {
        return adj.get(u);
    }

    public int addEdge(int u, int v, int cap, long cost) {
        Edge e = new Edge(u, v, cap, cost);
        Edge r = new Edge(v, u, 0, -cost);
        e.reverse = r;
        r.reverse = e;
        adj.get(u).add(e);
        adj.get(v).add(r);
        forward.add(e);
        return forward.size() - 1;
    }

    public Edge edge(int id) {
        return forward.get(id);
    }

    public void push(Edge e, int amount) {
        e.flow += amount;
        e.reverse.flow -= amount;
    }
}
