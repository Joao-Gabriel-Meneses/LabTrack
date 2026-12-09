package com.labtrack.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "custody_event")
public class CustodyEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sample_id")
    private Sample sample;

    @Column(nullable = false)
    private int seq;

    @Column(name = "event_id", nullable = false, length = 60)
    private String eventId;

    @Column(name = "canon_version", nullable = false)
    private int canonVersion;

    @Column(nullable = false, length = 60)
    private String actor;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "temperature_c", precision = 6, scale = 3)
    private BigDecimal temperatureC;

    @Column(name = "prev_hash", nullable = false, length = 64)
    private String prevHash;

    @Column(nullable = false, length = 64)
    private String hash;

    protected CustodyEvent() {
    }

    public CustodyEvent(Sample sample, int seq, String eventId, int canonVersion, String actor, String action,
                        Instant occurredAt, BigDecimal temperatureC) {
        this.sample = sample;
        this.seq = seq;
        this.eventId = eventId;
        this.canonVersion = canonVersion;
        this.actor = actor;
        this.action = action;
        this.occurredAt = occurredAt;
        this.temperatureC = temperatureC;
    }

    public Long getId() { return id; }
    public Sample getSample() { return sample; }
    public int getSeq() { return seq; }
    public String getEventId() { return eventId; }
    public int getCanonVersion() { return canonVersion; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public Instant getOccurredAt() { return occurredAt; }
    public BigDecimal getTemperatureC() { return temperatureC; }
    public String getPrevHash() { return prevHash; }
    public String getHash() { return hash; }

    public void setPrevHash(String prevHash) { this.prevHash = prevHash; }
    public void setHash(String hash) { this.hash = hash; }

    public void setSeq(int seq) { this.seq = seq; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public void setActor(String actor) { this.actor = actor; }
    public void setAction(String action) { this.action = action; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public void setTemperatureC(BigDecimal temperatureC) { this.temperatureC = temperatureC; }
}
