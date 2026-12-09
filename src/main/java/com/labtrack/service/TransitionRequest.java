package com.labtrack.service;

import com.labtrack.domain.SampleStatus;

import java.util.Optional;

public record TransitionRequest(String operationId, Long sampleId, SampleStatus target, String actor, boolean emergency) {
    public Optional<String> formatViolation() {
        if (operationId == null || operationId.isBlank()) {
            return Optional.of("OPERATION_ID_REQUIRED");
        }
        if (actor == null || actor.isBlank()) {
            return Optional.of("ACTOR_REQUIRED");
        }
        if (target == null) {
            return Optional.of("TRANSITION_NOT_ALLOWED");
        }
        return Optional.empty();
    }
}
