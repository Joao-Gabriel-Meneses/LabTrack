package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Comparator;

@Entity
@Table(name = "sample")
public class Sample {
    public static final Comparator<Sample> PRIORITY_ORDER = Comparator
            .comparingInt((Sample s) -> s.getPriority().rank())
            .thenComparing(Sample::getCollectedAt)
            .thenComparing(Sample::getCode);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Protocol protocol;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "laboratory_id")
    private Laboratory laboratory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SampleStatus status;

    @Version
    private Long version;

    protected Sample() {
    }

    public Sample(String code, Priority priority, Protocol protocol, Instant collectedAt,
                  Laboratory laboratory, SampleStatus status) {
        this.code = code;
        this.priority = priority;
        this.protocol = protocol;
        this.collectedAt = collectedAt;
        this.laboratory = laboratory;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public Priority getPriority() { return priority; }
    public Protocol getProtocol() { return protocol; }
    public Instant getCollectedAt() { return collectedAt; }
    public Laboratory getLaboratory() { return laboratory; }
    public SampleStatus getStatus() { return status; }
    public Long getVersion() { return version; }

    public void setStatus(SampleStatus status) { this.status = status; }
}
