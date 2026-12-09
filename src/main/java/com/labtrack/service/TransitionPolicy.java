package com.labtrack.service;

import com.labtrack.domain.SampleStatus;
import com.labtrack.domain.StatusTransition;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public record TransitionPolicy(Set<String> allowedPairs) {
    public static TransitionPolicy from(Collection<StatusTransition> rows) {
        Set<String> pairs = new HashSet<>();
        for (StatusTransition t : rows) {
            pairs.add(t.getFromStatus().name() + ">" + t.getToStatus().name());
        }
        return new TransitionPolicy(Set.copyOf(pairs));
    }

    public boolean allows(SampleStatus from, SampleStatus to) {
        return allowedPairs.contains(from.name() + ">" + to.name());
    }
}
