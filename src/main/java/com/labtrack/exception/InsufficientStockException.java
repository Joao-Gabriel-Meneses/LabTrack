package com.labtrack.exception;

public class InsufficientStockException extends BusinessException {
    public InsufficientStockException() {
        super("INSUFFICIENT_STOCK");
    }
}
