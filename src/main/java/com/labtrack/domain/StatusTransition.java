package com.labtrack.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "status_transition",
       uniqueConstraints = @UniqueConstraint(columnNames = {"from_status", "to_status"}))
public class StatusTransition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", nullable = false, length = 20)
    private SampleStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private SampleStatus toStatus;

    @Column(name = "guard_expression", nullable = false, length = 300)
    private String guardExpression;

    protected StatusTransition() {
    }

    public StatusTransition(SampleStatus fromStatus, SampleStatus toStatus, String guardExpression) {
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.guardExpression = guardExpression;
    }

    public Long getId() { return id; }
    public SampleStatus getFromStatus() { return fromStatus; }
    public SampleStatus getToStatus() { return toStatus; }
    public String getGuardExpression() { return guardExpression; }

    public void setGuardExpression(String guardExpression) { this.guardExpression = guardExpression; }
}
