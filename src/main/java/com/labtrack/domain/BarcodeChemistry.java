package com.labtrack.domain;

public enum BarcodeChemistry {
    LIG,
    RAP,
    UNI;

    public boolean accepts(Protocol protocol) {
        return this == UNI || name().equals(protocol.name());
    }
}
