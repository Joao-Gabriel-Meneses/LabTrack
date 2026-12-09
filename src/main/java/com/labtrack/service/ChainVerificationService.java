package com.labtrack.service;

import com.labtrack.domain.Sample;
import com.labtrack.exception.NotFoundException;
import com.labtrack.repository.CustodyCheckpointRepository;
import com.labtrack.repository.CustodyEventRepository;
import com.labtrack.repository.SampleRepository;
import com.labtrack.repository.StatusTransitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChainVerificationService {
    private final SampleRepository samples;
    private final CustodyEventRepository events;
    private final CustodyCheckpointRepository checkpoints;
    private final StatusTransitionRepository transitions;
    private final ChainAuditor auditor;

    public ChainVerificationService(SampleRepository samples, CustodyEventRepository events,
                                    CustodyCheckpointRepository checkpoints, StatusTransitionRepository transitions,
                                    ChainAuditor auditor) {
        this.samples = samples;
        this.events = events;
        this.checkpoints = checkpoints;
        this.transitions = transitions;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public ChainVerification verify(Long sampleId) {
        Sample sample = samples.findById(sampleId).orElseThrow(() -> new NotFoundException("Amostra", sampleId));
        return auditor.audit(sample,
                events.findBySampleIdOrderBySeqAsc(sampleId),
                checkpoints.findBySampleId(sampleId).orElse(null),
                TransitionPolicy.from(transitions.findAll()));
    }
}
