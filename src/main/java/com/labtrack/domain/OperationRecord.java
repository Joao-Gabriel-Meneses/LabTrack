package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "operation_record")
public class OperationRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_id", nullable = false, unique = true, length = 80)
    private String operationId;

    @Column(nullable = false, length = 20)
    private String kind;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(nullable = false, length = 500)
    private String outcome;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OperationRecord() {
    }

    public OperationRecord(String operationId, String kind, String fingerprint, String outcome, Instant createdAt) {
        this.operationId = operationId;
        this.kind = kind;
        this.fingerprint = fingerprint;
        this.outcome = outcome;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getOperationId() { return operationId; }
    public String getKind() { return kind; }
    public String getFingerprint() { return fingerprint; }
    public String getOutcome() { return outcome; }
    public Instant getCreatedAt() { return createdAt; }
}
