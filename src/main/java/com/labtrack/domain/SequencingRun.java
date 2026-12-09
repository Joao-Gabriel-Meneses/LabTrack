package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "sequencing_run")
public class SequencingRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SequencingRun() {
    }

    public SequencingRun(String code, Instant createdAt) {
        this.code = code;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public Instant getCreatedAt() { return createdAt; }
}
