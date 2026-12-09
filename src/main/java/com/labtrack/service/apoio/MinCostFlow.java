package com.labtrack.service.apoio;

import com.labtrack.util.FlowGraph;

import java.util.Arrays;

/**
 * Fluxo de custo mínimo por caminhos mínimos sucessivos sobre {@link FlowGraph}.
 * Potenciais iniciais via Bellman-Ford (aceita custos negativos sem ciclos negativos),
 * depois Dijkstra denso com custos reduzidos.
 */
public final class MinCostFlow {
    private static final long INF = Long.MAX_VALUE / 4;

    public record Result(long flow, long cost) {
    }

    private MinCostFlow() {
    }

    /**
     * @param maxFlow       limite superior de fluxo a enviar
     * @param onlyImproving se true, para quando o caminho mínimo tiver custo >= 0 (fluxo de custo mínimo
     *                      com quantidade livre); se false, envia o máximo possível (fluxo máximo de custo mínimo)
     */
    public static Result solve(FlowGraph g, int s, int t, long maxFlow, boolean onlyImproving) {
        int n = g.vertices();
        long[] h = initialPotentials(g, s);
        long[] dist = new long[n];
        FlowGraph.Edge[] via = new FlowGraph.Edge[n];
        boolean[] done = new boolean[n];
        long flow = 0;
        long cost = 0;
        while (flow < maxFlow) {
            Arrays.fill(dist, INF);
            Arrays.fill(via, null);
            Arrays.fill(done, false);
            dist[s] = 0;
            for (int iter = 0; iter < n; iter++) {
                int u = -1;
                for (int v = 0; v < n; v++) {
                    if (!done[v] && dist[v] < INF && (u < 0 || dist[v] < dist[u])) {
                        u = v;
                    }
                }
                if (u < 0) {
                    break;
                }
                done[u] = true;
                for (FlowGraph.Edge e : g.out(u)) {
                    if (e.residual() <= 0 || h[e.to] >= INF) {
                        continue;
                    }
                    long nd = dist[u] + e.cost + h[u] - h[e.to];
                    if (nd < dist[e.to]) {
                        dist[e.to] = nd;
                        via[e.to] = e;
                    }
                }
            }
            if (dist[t] >= INF) {
                break;
            }
            for (int v = 0; v < n; v++) {
                if (dist[v] < INF) {
                    h[v] += dist[v];
                }
            }
            long pathCost = h[t] - h[s];
            if (onlyImproving && pathCost >= 0) {
                break;
            }
            long push = maxFlow - flow;
            for (int v = t; v != s; v = via[v].from) {
                push = Math.min(push, via[v].residual());
            }
            for (int v = t; v != s; v = via[v].from) {
                g.push(via[v], (int) push);
            }
            flow += push;
            cost += push * pathCost;
        }
        return new Result(flow, cost);
    }

    private static long[] initialPotentials(FlowGraph g, int s) {
        int n = g.vertices();
        long[] h = new long[n];
        Arrays.fill(h, INF);
        h[s] = 0;
        for (int round = 0; round < n; round++) {
            boolean changed = false;
            for (int u = 0; u < n; u++) {
                if (h[u] >= INF) {
                    continue;
                }
                for (FlowGraph.Edge e : g.out(u)) {
                    if (e.residual() > 0 && h[u] + e.cost < h[e.to]) {
                        h[e.to] = h[u] + e.cost;
                        changed = true;
                    }
                }
            }
            if (!changed) {
                break;
            }
        }
        return h;
    }
}
