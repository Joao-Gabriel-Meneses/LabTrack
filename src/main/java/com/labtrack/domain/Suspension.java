package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "suspension")
public class Suspension {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sample_id")
    private Sample sample;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(nullable = false, length = 120)
    private String reason;

    protected Suspension() {
    }

    public Suspension(Sample sample, Instant startsAt, Instant endsAt, String reason) {
        this.sample = sample;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reason = reason;
    }

    public Long getId() { return id; }
    public Sample getSample() { return sample; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getReason() { return reason; }
}
