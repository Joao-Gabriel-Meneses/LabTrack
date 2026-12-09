package com.labtrack.domain;

import jakarta.persistence.*;

import com.labtrack.util.Intervals.Span;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lab_calendar")
public class LabCalendar {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "laboratory_id", unique = true)
    private Laboratory laboratory;

    @Column(nullable = false, length = 40)
    private String zone;

    @Column(name = "day_start", nullable = false, length = 5)
    private String dayStart;

    @Column(name = "day_end", nullable = false, length = 5)
    private String dayEnd;

    @Column(name = "break_start", length = 5)
    private String breakStart;

    @Column(name = "break_end", length = 5)
    private String breakEnd;

    @Column(name = "sla_minutes", nullable = false)
    private int slaMinutes;

    protected LabCalendar() {
    }

    public LabCalendar(Laboratory laboratory, String zone, LocalTime dayStart, LocalTime dayEnd,
                       LocalTime breakStart, LocalTime breakEnd, int slaMinutes) {
        this.laboratory = laboratory;
        this.zone = zone;
        this.dayStart = hhmm(dayStart);
        this.dayEnd = hhmm(dayEnd);
        this.breakStart = hhmm(breakStart);
        this.breakEnd = hhmm(breakEnd);
        this.slaMinutes = slaMinutes;
    }

    public Long getId() { return id; }
    public Laboratory getLaboratory() { return laboratory; }
    public String getZone() { return zone; }
    public LocalTime getDayStart() { return time(dayStart); }
    public LocalTime getDayEnd() { return time(dayEnd); }
    public LocalTime getBreakStart() { return time(breakStart); }
    public LocalTime getBreakEnd() { return time(breakEnd); }
    public int getSlaMinutes() { return slaMinutes; }

    public List<Span> windowsOn(LocalDate day) {
        ZoneId z = ZoneId.of(zone);
        List<Span> out = new ArrayList<>();
        LocalTime dayStart = getDayStart(), dayEnd = getDayEnd(), breakStart = getBreakStart(), breakEnd = getBreakEnd();
        if (breakStart != null && breakEnd != null) {
            out.add(new Span(day.atTime(dayStart).atZone(z).toInstant(), day.atTime(breakStart).atZone(z).toInstant()));
            out.add(new Span(day.atTime(breakEnd).atZone(z).toInstant(), day.atTime(dayEnd).atZone(z).toInstant()));
        } else {
            out.add(new Span(day.atTime(dayStart).atZone(z).toInstant(), day.atTime(dayEnd).atZone(z).toInstant()));
        }
        return out;
    }

    public void reconfigure(String zone, LocalTime dayStart, LocalTime dayEnd, LocalTime breakStart, LocalTime breakEnd,
                            int slaMinutes) {
        this.zone = zone;
        this.dayStart = hhmm(dayStart);
        this.dayEnd = hhmm(dayEnd);
        this.breakStart = hhmm(breakStart);
        this.breakEnd = hhmm(breakEnd);
        this.slaMinutes = slaMinutes;
    }

    public void setBreak(LocalTime start, LocalTime end) { this.breakStart = hhmm(start); this.breakEnd = hhmm(end); }

    private static String hhmm(LocalTime t) {
        return t == null ? null : t.toString();
    }

    private static LocalTime time(String s) {
        return s == null ? null : LocalTime.parse(s);
    }
    public void setSlaMinutes(int slaMinutes) { this.slaMinutes = slaMinutes; }
}
