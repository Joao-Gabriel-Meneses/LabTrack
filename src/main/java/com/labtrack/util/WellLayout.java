package com.labtrack.util;

public final class WellLayout {
    public static final int ROWS = 8;
    public static final int COLUMNS = 12;
    public static final int SIZE = ROWS * COLUMNS;

    private WellLayout() {
    }

    public static String wellName(int index) {
        if (index < 0 || index >= SIZE) {
            throw new IllegalArgumentException("índice de poço inválido: " + index);
        }
        char row = (char) ('A' + (index % ROWS));
        int col = (index / ROWS) + 1;
        return row + Integer.toString(col);
    }

    public static int indexOf(String well) {
        if (well == null || well.length() < 2) {
            throw new IllegalArgumentException("poço inválido: " + well);
        }
        int row = Character.toUpperCase(well.charAt(0)) - 'A';
        int col = Integer.parseInt(well.substring(1));
        if (row < 0 || row >= ROWS || col < 1 || col > COLUMNS) {
            throw new IllegalArgumentException("poço inválido: " + well);
        }
        return (col - 1) * ROWS + row;
    }
}
