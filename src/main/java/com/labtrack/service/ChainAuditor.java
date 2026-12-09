package com.labtrack.service;

import com.labtrack.domain.CustodyCheckpoint;
import com.labtrack.domain.CustodyEvent;
import com.labtrack.domain.Sample;

import java.util.List;

public interface ChainAuditor {
    ChainVerification audit(Sample sample, List<CustodyEvent> events, CustodyCheckpoint checkpoint, TransitionPolicy policy);
}
