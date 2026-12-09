package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "custody_checkpoint")
public class CustodyCheckpoint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sample_id", unique = true)
    private Sample sample;

    @Column(nullable = false)
    private int seq;

    @Column(nullable = false, length = 64)
    private String hash;

    @Column(name = "anchored_at", nullable = false)
    private Instant anchoredAt;

    protected CustodyCheckpoint() {
    }

    public CustodyCheckpoint(Sample sample, int seq, String hash, Instant anchoredAt) {
        this.sample = sample;
        this.seq = seq;
        this.hash = hash;
        this.anchoredAt = anchoredAt;
    }

    public Long getId() { return id; }
    public Sample getSample() { return sample; }
    public int getSeq() { return seq; }
    public String getHash() { return hash; }
    public Instant getAnchoredAt() { return anchoredAt; }

    public void update(int seq, String hash, Instant anchoredAt) {
        this.seq = seq;
        this.hash = hash;
        this.anchoredAt = anchoredAt;
    }
}
