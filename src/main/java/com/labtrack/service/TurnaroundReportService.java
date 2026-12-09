package com.labtrack.service;

import com.labtrack.domain.CustodyCheckpoint;
import com.labtrack.domain.CustodyEvent;
import com.labtrack.domain.Holiday;
import com.labtrack.domain.LabCalendar;
import com.labtrack.domain.Laboratory;
import com.labtrack.domain.Sample;
import com.labtrack.domain.Suspension;
import com.labtrack.exception.BusinessException;
import com.labtrack.repository.*;
import com.labtrack.util.Intervals;
import com.labtrack.util.Intervals.Span;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

@Service
public class TurnaroundReportService {
    private static final String RECEIVED = "STATUS:RECEBIDA";
    private static final String REPORTED = "STATUS:LAUDADA";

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
        if (from == null || to == null || from.isAfter(to)) {
            throw new BusinessException("INVALID_RANGE");
        }
        List<Long> ids = events.findSampleIdsWithAction(REPORTED);
        if (ids.isEmpty()) {
            return List.of();
        }

        // Eventos primeiro: amostras e laboratórios ficam gerenciados, sem proxies nas consultas seguintes.
        Map<Long, List<CustodyEvent>> eventsBySample = new LinkedHashMap<>();
        Map<Long, Sample> sampleById = new HashMap<>();
        for (CustodyEvent e : events.findAllWithSampleBySampleIdIn(ids)) {
            Sample s = e.getSample();
            sampleById.putIfAbsent(s.getId(), s);
            eventsBySample.computeIfAbsent(s.getId(), k -> new ArrayList<>()).add(e);
        }
        Map<Long, CustodyCheckpoint> checkpointBySample = new HashMap<>();
        for (CustodyCheckpoint c : checkpoints.findBySampleIdIn(ids)) {
            checkpointBySample.put(c.getSample().getId(), c);
        }
        Map<Long, List<Span>> suspensionsBySample = new HashMap<>();
        for (Suspension s : suspensions.findBySampleIdIn(ids)) {
            if (s.getEndsAt().isAfter(s.getStartsAt())) {
                suspensionsBySample.computeIfAbsent(s.getSample().getId(), k -> new ArrayList<>())
                        .add(new Span(s.getStartsAt(), s.getEndsAt()));
            }
        }
        Set<LocalDate> globalHolidays = new HashSet<>();
        Map<Long, Set<LocalDate>> labHolidays = new HashMap<>();
        for (Holiday h : holidays.findAllWithLab()) {
            if (h.getLaboratory() == null) {
                globalHolidays.add(h.getDate());
            } else {
                labHolidays.computeIfAbsent(h.getLaboratory().getId(), k -> new HashSet<>()).add(h.getDate());
            }
        }
        Map<Long, LabCalendar> calendarByLab = new HashMap<>();
        for (LabCalendar c : calendars.findAllWithLab()) {
            calendarByLab.put(c.getLaboratory().getId(), c);
        }
        TransitionPolicy policy = TransitionPolicy.from(transitions.findAll());

        Map<String, List<Long>> minutesByLab = new TreeMap<>();
        Map<String, Integer> slaByLab = new HashMap<>();
        for (Map.Entry<Long, List<CustodyEvent>> entry : eventsBySample.entrySet()) {
            Sample sample = sampleById.get(entry.getKey());
            Laboratory lab = sample.getLaboratory();
            LabCalendar calendar = calendarByLab.get(lab.getId());
            if (calendar == null) {
                continue;
            }
            List<CustodyEvent> history = entry.getValue();
            ChainVerification audit = auditor.audit(sample, history, checkpointBySample.get(sample.getId()), policy);
            if (audit == null || !audit.valid()) {
                continue;
            }
            Map<String, CustodyEvent> firstById = new HashMap<>();
            for (CustodyEvent e : history) {
                firstById.putIfAbsent(e.getEventId(), e);
            }
            Instant received = null;
            Instant reported = null;
            for (String id : audit.canonicalEventIds()) {
                CustodyEvent e = firstById.get(id);
                if (e == null) {
                    continue;
                }
                if (received == null && RECEIVED.equals(e.getAction())) {
                    received = e.getOccurredAt();
                }
                if (reported == null && REPORTED.equals(e.getAction())) {
                    reported = e.getOccurredAt();
                }
            }
            if (received == null || reported == null) {
                continue;
            }
            ZoneId zone = ZoneId.of(calendar.getZone());
            LocalDate reportDay = LocalDate.ofInstant(reported, zone);
            if (reportDay.isBefore(from) || reportDay.isAfter(to)) {
                continue;
            }
            Set<LocalDate> labDays = labHolidays.getOrDefault(lab.getId(), Set.of());
            Duration worked = businessTime(received, reported, calendar, zone, globalHolidays, labDays,
                    merge(suspensionsBySample.getOrDefault(sample.getId(), List.of())));
            minutesByLab.computeIfAbsent(lab.getCode(), k -> new ArrayList<>()).add(worked.toMinutes());
            slaByLab.put(lab.getCode(), calendar.getSlaMinutes());
        }

        List<LabTurnaround> out = new ArrayList<>();
        for (Map.Entry<String, List<Long>> entry : minutesByLab.entrySet()) {
            List<Long> values = entry.getValue();
            values.sort(Comparator.naturalOrder());
            int n = values.size();
            int sla = slaByLab.get(entry.getKey());
            int within = 0;
            for (long v : values) {
                if (v <= sla) {
                    within++;
                }
            }
            out.add(new LabTurnaround(entry.getKey(), n, nearestRank(values, 50), nearestRank(values, 90), within));
        }
        return out;
    }

    private static long nearestRank(List<Long> sorted, int percentile) {
        int n = sorted.size();
        int rank = (percentile * n + 99) / 100;
        return sorted.get(Math.max(1, Math.min(rank, n)) - 1);
    }

    private static List<Span> merge(List<Span> spans) {
        if (spans.size() <= 1) {
            return spans;
        }
        List<Span> sorted = new ArrayList<>(spans);
        sorted.sort(Comparator.comparing(Span::start));
        List<Span> out = new ArrayList<>();
        Instant start = sorted.get(0).start();
        Instant end = sorted.get(0).end();
        for (int i = 1; i < sorted.size(); i++) {
            Span s = sorted.get(i);
            if (!s.start().isAfter(end)) {
                if (s.end().isAfter(end)) {
                    end = s.end();
                }
            } else {
                out.add(new Span(start, end));
                start = s.start();
                end = s.end();
            }
        }
        out.add(new Span(start, end));
        return out;
    }

    private static Duration businessTime(Instant start, Instant end, LabCalendar calendar, ZoneId zone,
                                         Set<LocalDate> globalHolidays, Set<LocalDate> labHolidays,
                                         List<Span> suspended) {
        if (!end.isAfter(start)) {
            return Duration.ZERO;
        }
        Span period = new Span(start, end);
        Duration total = Duration.ZERO;
        LocalDate last = LocalDate.ofInstant(end, zone);
        for (LocalDate day = LocalDate.ofInstant(start, zone); !day.isAfter(last); day = day.plusDays(1)) {
            DayOfWeek dow = day.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY
                    || globalHolidays.contains(day) || labHolidays.contains(day)) {
                continue;
            }
            for (Span window : calendar.windowsOn(day)) {
                Optional<Span> effective = Intervals.intersect(window, period);
                if (effective.isEmpty()) {
                    continue;
                }
                total = total.plus(effective.get().length());
                for (Span s : suspended) {
                    Optional<Span> overlap = Intervals.intersect(effective.get(), s);
                    if (overlap.isPresent()) {
                        total = total.minus(overlap.get().length());
                    }
                }
            }
        }
        return total.isNegative() ? Duration.ZERO : total;
    }
}
