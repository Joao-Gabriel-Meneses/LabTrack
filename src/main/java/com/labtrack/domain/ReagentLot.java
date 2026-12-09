package com.labtrack.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "reagent_lot")
public class ReagentLot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "stock_units", nullable = false)
    private int stockUnits;

    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "lot_family",
            joinColumns = @JoinColumn(name = "lot_id"),
            inverseJoinColumns = @JoinColumn(name = "reagent_id"))
    private Set<Reagent> families = new HashSet<>();

    @Version
    private Long version;

    protected ReagentLot() {
    }

    public ReagentLot(String code, int stockUnits, LocalDate expiresOn, Set<Reagent> families) {
        this.code = code;
        this.stockUnits = stockUnits;
        this.expiresOn = expiresOn;
        this.families = new HashSet<>(families);
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public int getStockUnits() { return stockUnits; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public Set<Reagent> getFamilies() { return families; }
    public Long getVersion() { return version; }

    public boolean serves(String reagentCode) {
        return families.stream().anyMatch(r -> r.getCode().equals(reagentCode));
    }

    public void setStockUnits(int stockUnits) { this.stockUnits = stockUnits; }
    public void setExpiresOn(LocalDate expiresOn) { this.expiresOn = expiresOn; }
}
