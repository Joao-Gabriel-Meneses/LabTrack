package com.labtrack.service;

import com.labtrack.domain.CustodyCheckpoint;
import com.labtrack.domain.CustodyEvent;
import com.labtrack.domain.Sample;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustodyChainVerifier implements ChainAuditor {
    private final CustodyLedger ledger;

    public CustodyChainVerifier(CustodyLedger ledger) {
        this.ledger = ledger;
    }

    @Override
    public ChainVerification audit(Sample sample, List<CustodyEvent> events, CustodyCheckpoint checkpoint,
                                   TransitionPolicy policy) {
        throw new UnsupportedOperationException("TAREFA 1 não implementada");
    }
}
