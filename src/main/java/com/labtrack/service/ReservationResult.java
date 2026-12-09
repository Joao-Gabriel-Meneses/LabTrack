package com.labtrack.service;

import java.util.List;

public record ReservationResult(String requestId, String runCode, List<Line> lines, boolean replayed) {
    public record Line(String reagentCode, String lotCode, int units) {
    }
}
