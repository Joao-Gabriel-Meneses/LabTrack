package com.labtrack.service;

import com.labtrack.domain.Sample;
import com.labtrack.domain.SampleStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class StatusWriter {
    private final CustodyLedger ledger;
    private final Clock clock;

    public StatusWriter(CustodyLedger ledger, Clock clock) {
        this.ledger = ledger;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void apply(Sample sample, SampleStatus target, String actor) {
        sample.setStatus(target);
        ledger.append(sample, actor, "STATUS:" + target.name(), clock.instant(), null);
    }
}
