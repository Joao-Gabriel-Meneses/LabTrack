package com.labtrack.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "barcode")
public class Barcode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @Column(name = "slot_position", nullable = false, unique = true)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private BarcodeChemistry chemistry;

    @Column(nullable = false)
    private boolean blocked;

    protected Barcode() {
    }

    public Barcode(String code, int position, BarcodeChemistry chemistry, boolean blocked) {
        this.code = code;
        this.position = position;
        this.chemistry = chemistry;
        this.blocked = blocked;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public int getPosition() { return position; }
    public BarcodeChemistry getChemistry() { return chemistry; }
    public boolean isBlocked() { return blocked; }

    public void setBlocked(boolean blocked) { this.blocked = blocked; }
    public void setChemistry(BarcodeChemistry chemistry) { this.chemistry = chemistry; }
}
