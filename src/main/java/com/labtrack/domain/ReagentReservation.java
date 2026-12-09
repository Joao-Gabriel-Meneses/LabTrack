package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "reagent_reservation",
       uniqueConstraints = @UniqueConstraint(columnNames = {"request_id", "reagent_id", "lot_id"}))
public class ReagentReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, length = 80)
    private String requestId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "reagent_id")
    private Reagent reagent;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "lot_id")
    private ReagentLot lot;

    @Column(name = "run_code", nullable = false, length = 40)
    private String runCode;

    @Column(nullable = false)
    private int units;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ReagentReservation() {
    }

    public ReagentReservation(String requestId, Reagent reagent, ReagentLot lot, String runCode, int units,
                              Instant createdAt) {
        this.requestId = requestId;
        this.reagent = reagent;
        this.lot = lot;
        this.runCode = runCode;
        this.units = units;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getRequestId() { return requestId; }
    public Reagent getReagent() { return reagent; }
    public ReagentLot getLot() { return lot; }
    public String getRunCode() { return runCode; }
    public int getUnits() { return units; }
    public Instant getCreatedAt() { return createdAt; }
}
