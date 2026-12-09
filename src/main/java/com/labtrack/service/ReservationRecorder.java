package com.labtrack.service;

import com.labtrack.domain.Reagent;
import com.labtrack.domain.ReagentLot;
import com.labtrack.domain.ReagentReservation;
import com.labtrack.repository.ReagentReservationRepository;
import com.labtrack.util.FaultPoint;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class ReservationRecorder {
    private final ReagentReservationRepository reservations;
    private final FaultPoint faults;
    private final Clock clock;

    public ReservationRecorder(ReagentReservationRepository reservations, FaultPoint faults, Clock clock) {
        this.reservations = reservations;
        this.faults = faults;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public ReagentReservation record(String requestId, Reagent reagent, ReagentLot lot, String runCode, int units) {
        ReagentReservation saved = reservations.save(
                new ReagentReservation(requestId, reagent, lot, runCode, units, clock.instant()));
        faults.check("RESERVATION_LINE");
        return saved;
    }
}
