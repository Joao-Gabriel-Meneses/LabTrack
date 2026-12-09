package com.labtrack.service;

import com.labtrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TurnaroundReportService {
    private final CustodyEventRepository events;
    private final CustodyCheckpointRepository checkpoints;
    private final SuspensionRepository suspensions;
    private final HolidayRepository holidays;
    private final LabCalendarRepository calendars;
    private final StatusTransitionRepository transitions;
    private final ChainAuditor auditor;

    public TurnaroundReportService(CustodyEventRepository events, CustodyCheckpointRepository checkpoints,
                                   SuspensionRepository suspensions, HolidayRepository holidays,
                                   LabCalendarRepository calendars, StatusTransitionRepository transitions,
                                   ChainAuditor auditor) {
        this.events = events;
        this.checkpoints = checkpoints;
        this.suspensions = suspensions;
        this.holidays = holidays;
        this.calendars = calendars;
        this.transitions = transitions;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public List<LabTurnaround> report(LocalDate from, LocalDate to) {
        throw new UnsupportedOperationException("TAREFA 5 não implementada");
    }
}
