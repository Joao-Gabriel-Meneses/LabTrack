package com.labtrack.service;

import com.labtrack.domain.SampleStatus;

public record TransitionResult(Long sampleId, SampleStatus status, boolean replayed) {
}
