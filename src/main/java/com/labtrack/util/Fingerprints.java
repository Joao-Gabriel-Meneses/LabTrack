package com.labtrack.util;

import com.labtrack.service.ReservationRequest;
import com.labtrack.service.TransitionRequest;

import java.util.Comparator;
import java.util.stream.Collectors;

public final class Fingerprints {
    private Fingerprints() {
    }

    public static String transition(TransitionRequest r) {
        return Hashing.sha256Hex("T|" + r.sampleId() + "|" + r.target() + "|" + r.actor() + "|" + r.emergency());
    }

    public static String reservation(ReservationRequest r) {
        String items = r.items().stream()
                .sorted(Comparator.comparing(ReservationRequest.Item::reagentCode))
                .map(i -> i.reagentCode() + "=" + i.units())
                .collect(Collectors.joining(","));
        return Hashing.sha256Hex("R|" + r.runCode() + "|" + items);
    }
}
