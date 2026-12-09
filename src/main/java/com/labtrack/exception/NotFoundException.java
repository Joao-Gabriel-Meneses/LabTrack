package com.labtrack.exception;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String what, Object key) {
        super(what + " não encontrado(a): " + key);
    }
}
