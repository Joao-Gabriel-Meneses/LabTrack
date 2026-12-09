package com.labtrack.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "reagent")
public class Reagent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    protected Reagent() {
    }

    public Reagent(String code) {
        this.code = code;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
}
