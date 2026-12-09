package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.repository.OperationRecordRepository;
import com.labtrack.repository.SampleRepository;
import com.labtrack.repository.StatusTransitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

@Service
public class SampleStateMachine {
    private final SampleRepository samples;
    private final StatusTransitionRepository transitions;
    private final OperationRecordRepository operations;
    private final GuardFacts facts;
    private final StatusWriter writer;
    private final TransactionTemplate tx;
    private final LabTrackProperties props;
    private final Clock clock;

    public SampleStateMachine(SampleRepository samples, StatusTransitionRepository transitions,
                              OperationRecordRepository operations, GuardFacts facts, StatusWriter writer,
                              TransactionTemplate tx, LabTrackProperties props, Clock clock) {
        this.samples = samples;
        this.transitions = transitions;
        this.operations = operations;
        this.facts = facts;
        this.writer = writer;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    public TransitionResult transition(TransitionRequest req) {
        throw new UnsupportedOperationException("TAREFA 3 não implementada");
    }
}
