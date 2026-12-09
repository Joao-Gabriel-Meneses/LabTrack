package com.labtrack.service;

import com.labtrack.domain.CustodyCheckpoint;
import com.labtrack.domain.CustodyEvent;
import com.labtrack.domain.Sample;
import com.labtrack.domain.SampleStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class CustodyChainVerifier implements ChainAuditor {
    static final String CHECKPOINT_UNREACHABLE = "CHECKPOINT_UNREACHABLE";
    static final String ORPHAN_EVENTS = "ORPHAN_EVENTS";
    static final String STATE_MISMATCH = "STATE_MISMATCH";
    private static final String STATUS_PREFIX = "STATUS:";

    private static final Comparator<String> NULLS_FIRST = Comparator.nullsFirst(Comparator.naturalOrder());
    private static final Comparator<CustodyEvent> PAIR_ORDER = Comparator
            .comparing(CustodyEvent::getEventId, NULLS_FIRST)
            .thenComparing(CustodyEvent::getHash, NULLS_FIRST);
    private static final Comparator<CustodyEvent> ORPHAN_ORDER = Comparator
            .comparingInt(CustodyEvent::getSeq)
            .thenComparing(PAIR_ORDER);

    private final CustodyLedger ledger;

    public CustodyChainVerifier(CustodyLedger ledger) {
        this.ledger = ledger;
    }

    /** Nó da árvore de históricos válidos (um por visita). */
    private static final class Node {
        final CustodyEvent event;
        final Node parent;
        final int depth;
        final SampleStatus state;
        final String hash;
        int next;
        int len;
        Node best;

        Node(CustodyEvent event, Node parent, int depth, SampleStatus state, String hash) {
            this.event = event;
            this.parent = parent;
            this.depth = depth;
            this.state = state;
            this.hash = hash;
        }
    }

    private record CopyKey(String eventId, String hash) {
    }

    @Override
    public ChainVerification audit(Sample sample, List<CustodyEvent> events, CustodyCheckpoint checkpoint,
                                   TransitionPolicy policy) {
        List<CustodyEvent> distinct = deduplicate(events);

        Map<String, List<CustodyEvent>> byPrev = new HashMap<>();
        for (CustodyEvent e : distinct) {
            if (intact(e)) {
                byPrev.computeIfAbsent(e.getPrevHash(), k -> new ArrayList<>(1)).add(e);
            }
        }

        Node root = new Node(null, null, 0, SampleStatus.CADASTRADA, ledger.genesisHash(sample));
        Node checkpointNode = explore(root, byPrev, checkpoint, policy);

        List<Node> path;
        if (checkpoint != null) {
            if (checkpointNode == null) {
                List<CustodyEvent> all = new ArrayList<>(distinct);
                all.sort(ORPHAN_ORDER);
                return ChainVerification.broken(checkpoint.getSeq(), CHECKPOINT_UNREACHABLE, List.of(), ids(all));
            }
            path = new ArrayList<>();
            for (Node n = checkpointNode; n != root; n = n.parent) {
                path.add(n);
            }
            Collections.reverse(path);
            descend(checkpointNode, path);
        } else {
            path = new ArrayList<>();
            descend(root, path);
        }

        List<String> canonicalIds = new ArrayList<>(path.size());
        Set<CustodyEvent> selected = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Node n : path) {
            canonicalIds.add(n.event.getEventId());
            selected.add(n.event);
        }

        List<CustodyEvent> orphans = new ArrayList<>();
        for (CustodyEvent e : distinct) {
            if (!selected.contains(e)) {
                orphans.add(e);
            }
        }
        if (!orphans.isEmpty()) {
            orphans.sort(ORPHAN_ORDER);
            return ChainVerification.broken(orphans.get(0).getSeq(), ORPHAN_EVENTS, canonicalIds, ids(orphans));
        }

        SampleStatus rebuilt = path.isEmpty() ? SampleStatus.CADASTRADA : path.get(path.size() - 1).state;
        if (rebuilt != sample.getStatus()) {
            return ChainVerification.broken(path.size(), STATE_MISMATCH, canonicalIds, List.of());
        }
        return ChainVerification.ok(canonicalIds);
    }

    private static List<CustodyEvent> deduplicate(List<CustodyEvent> events) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        Set<CopyKey> seen = new HashSet<>(events.size() * 2);
        List<CustodyEvent> out = new ArrayList<>(events.size());
        for (CustodyEvent e : events) {
            if (e != null && seen.add(new CopyKey(e.getEventId(), e.getHash()))) {
                out.add(e);
            }
        }
        return out;
    }

    private static boolean intact(CustodyEvent e) {
        try {
            return e.getHash() != null && e.getHash().equals(CustodyLedger.chainHash(e.getPrevHash(), e));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * DFS iterativa a partir da gênese. Constrói apenas nós que estendem um histórico válido,
     * calcula em pós-ordem o maior comprimento descendente e o melhor filho, e devolve o nó
     * correspondente ao checkpoint (ou null).
     */
    private static Node explore(Node root, Map<String, List<CustodyEvent>> byPrev, CustodyCheckpoint checkpoint,
                                TransitionPolicy policy) {
        Node checkpointNode = null;
        Set<String> onPath = new HashSet<>();
        Deque<Node> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            Node n = stack.peek();
            List<CustodyEvent> candidates = byPrev.getOrDefault(n.hash, List.of());
            if (n.next < candidates.size()) {
                CustodyEvent c = candidates.get(n.next++);
                SampleStatus state = accept(n, c, onPath, policy);
                if (state != null) {
                    Node child = new Node(c, n, n.depth + 1, state, c.getHash());
                    onPath.add(c.getEventId());
                    stack.push(child);
                    if (checkpointNode == null && checkpoint != null && child.depth == checkpoint.getSeq()
                            && Objects.equals(c.getHash(), checkpoint.getHash())) {
                        checkpointNode = child;
                    }
                }
                continue;
            }
            stack.pop();
            if (n.event != null) {
                onPath.remove(n.event.getEventId());
                n.len += 1;
            }
            Node p = n.parent;
            if (p != null) {
                if (p.best == null || n.len > p.best.len
                        || (n.len == p.best.len && PAIR_ORDER.compare(n.event, p.best.event) < 0)) {
                    p.best = n;
                    p.len = n.len;
                }
            }
        }
        return checkpointNode;
    }

    /** Devolve o estado após o evento, ou null se o evento não puder estender o histórico. */
    private static SampleStatus accept(Node parent, CustodyEvent c, Set<String> onPath, TransitionPolicy policy) {
        if (c.getSeq() != parent.depth + 1) {
            return null;
        }
        if (parent.event != null && (c.getOccurredAt() == null
                || c.getOccurredAt().isBefore(parent.event.getOccurredAt()))) {
            return null;
        }
        if (onPath.contains(c.getEventId())) {
            return null;
        }
        String action = c.getAction();
        if (action != null && action.startsWith(STATUS_PREFIX)) {
            SampleStatus target = statusNamed(action.substring(STATUS_PREFIX.length()));
            if (target == null || policy == null || !policy.allows(parent.state, target)) {
                return null;
            }
            return target;
        }
        return parent.state;
    }

    private static SampleStatus statusNamed(String name) {
        for (SampleStatus s : SampleStatus.values()) {
            if (s.name().equals(name)) {
                return s;
            }
        }
        return null;
    }

    private static void descend(Node from, List<Node> path) {
        for (Node n = from.best; n != null; n = n.best) {
            path.add(n);
        }
    }

    private static List<String> ids(List<CustodyEvent> events) {
        List<String> out = new ArrayList<>(events.size());
        for (CustodyEvent e : events) {
            out.add(e.getEventId());
        }
        return out;
    }
}
