package com.labtrack.domain;

public enum Priority {
    ROTINA(2),
    PESQUISA(3),
    URGENTE(1);

    private final int rank;

    Priority(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }
}
