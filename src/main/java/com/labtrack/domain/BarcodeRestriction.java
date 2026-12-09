package com.labtrack.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "barcode_restriction",
       uniqueConstraints = @UniqueConstraint(columnNames = {"sample_id", "barcode_code"}))
public class BarcodeRestriction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sample_id")
    private Sample sample;

    @Column(name = "barcode_code", nullable = false, length = 10)
    private String barcodeCode;

    protected BarcodeRestriction() {
    }

    public BarcodeRestriction(Sample sample, String barcodeCode) {
        this.sample = sample;
        this.barcodeCode = barcodeCode;
    }

    public Long getId() { return id; }
    public Sample getSample() { return sample; }
    public String getBarcodeCode() { return barcodeCode; }
}
