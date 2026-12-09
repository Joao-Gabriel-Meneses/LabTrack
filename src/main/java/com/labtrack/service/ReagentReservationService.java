package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.repository.OperationRecordRepository;
import com.labtrack.repository.ReagentLotRepository;
import com.labtrack.repository.ReagentRepository;
import com.labtrack.repository.ReagentReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

@Service
public class ReagentReservationService {
    private final ReagentRepository reagents;
    private final ReagentLotRepository lots;
    private final ReagentReservationRepository reservations;
    private final ReservationRecorder recorder;
    private final OperationRecordRepository operations;
    private final TransactionTemplate tx;
    private final LabTrackProperties props;
    private final Clock clock;

    public ReagentReservationService(ReagentRepository reagents, ReagentLotRepository lots,
                                     ReagentReservationRepository reservations, ReservationRecorder recorder,
                                     OperationRecordRepository operations, TransactionTemplate tx,
                                     LabTrackProperties props, Clock clock) {
        this.reagents = reagents;
        this.lots = lots;
        this.reservations = reservations;
        this.recorder = recorder;
        this.operations = operations;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    public ReservationResult reserve(ReservationRequest req) {
        throw new UnsupportedOperationException("TAREFA 4 não implementada");
    }
}
