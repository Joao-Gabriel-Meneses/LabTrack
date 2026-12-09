package com.labtrack.service;

import java.util.List;

public record ChainVerification(boolean valid, Integer firstBrokenSeq, String reason,
                                List<String> canonicalEventIds, List<String> orphanEventIds) {
    public ChainVerification {
        canonicalEventIds = List.copyOf(canonicalEventIds);
        orphanEventIds = List.copyOf(orphanEventIds);
    }

    public static ChainVerification ok(List<String> canonicalEventIds) {
        return new ChainVerification(true, null, null, canonicalEventIds, List.of());
    }

    public static ChainVerification broken(int seq, String reason, List<String> canonicalEventIds,
                                           List<String> orphanEventIds) {
        return new ChainVerification(false, seq, reason, canonicalEventIds, orphanEventIds);
    }
}
