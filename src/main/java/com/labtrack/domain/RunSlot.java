package com.labtrack.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "run_slot",
       uniqueConstraints = {
           @UniqueConstraint(columnNames = {"run_id", "well_index"}),
           @UniqueConstraint(columnNames = {"run_id", "barcode"})
       })
public class RunSlot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id")
    private SequencingRun run;

    @Column(nullable = false, length = 3)
    private String well;

    @Column(name = "well_index", nullable = false)
    private int wellIndex;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sample_id", unique = true)
    private Sample sample;

    @Enumerated(EnumType.STRING)
    @Column(name = "control_type", length = 10)
    private ControlType controlType;

    @Column(nullable = false, length = 10)
    private String barcode;

    protected RunSlot() {
    }

    public static RunSlot forSample(SequencingRun run, int wellIndex, String well, Sample sample, String barcode) {
        RunSlot s = new RunSlot();
        s.run = run;
        s.wellIndex = wellIndex;
        s.well = well;
        s.sample = sample;
        s.barcode = barcode;
        return s;
    }

    public static RunSlot forControl(SequencingRun run, int wellIndex, String well, ControlType type, String barcode) {
        RunSlot s = new RunSlot();
        s.run = run;
        s.wellIndex = wellIndex;
        s.well = well;
        s.controlType = type;
        s.barcode = barcode;
        return s;
    }

    public Long getId() { return id; }
    public SequencingRun getRun() { return run; }
    public String getWell() { return well; }
    public int getWellIndex() { return wellIndex; }
    public Sample getSample() { return sample; }
    public ControlType getControlType() { return controlType; }
    public String getBarcode() { return barcode; }
}
