package com.labtrack.service;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record ReservationRequest(String requestId, String runCode, List<Item> items) {
    public record Item(String reagentCode, int units) {
    }

    public Optional<String> formatViolation() {
        if (requestId == null || requestId.isBlank()) {
            return Optional.of("REQUEST_ID_REQUIRED");
        }
        if (runCode == null || runCode.isBlank()) {
            return Optional.of("RUN_CODE_REQUIRED");
        }
        if (items == null || items.isEmpty()) {
            return Optional.of("EMPTY_REQUEST");
        }
        for (Item i : items) {
            if (i == null || i.reagentCode() == null || i.reagentCode().isBlank() || i.units() <= 0) {
                return Optional.of("INVALID_UNITS");
            }
        }
        Set<String> codes = new HashSet<>();
        for (Item i : items) {
            if (!codes.add(i.reagentCode())) {
                return Optional.of("DUPLICATE_ITEM");
            }
        }
        return Optional.empty();
    }
}
