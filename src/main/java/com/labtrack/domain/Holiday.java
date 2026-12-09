package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "holiday",
       uniqueConstraints = @UniqueConstraint(columnNames = {"holiday_date", "laboratory_id"}))
public class Holiday {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "holiday_date", nullable = false)
    private LocalDate date;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "laboratory_id")
    private Laboratory laboratory;

    @Column(nullable = false, length = 120)
    private String description;

    protected Holiday() {
    }

    public Holiday(LocalDate date, Laboratory laboratory, String description) {
        this.date = date;
        this.laboratory = laboratory;
        this.description = description;
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public Laboratory getLaboratory() { return laboratory; }
    public String getDescription() { return description; }
}
