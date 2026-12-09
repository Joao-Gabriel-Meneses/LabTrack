package com.labtrack.util;

import com.labtrack.domain.CustodyEvent;

import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class CanonicalFormat {
    public static final int LEGACY = 1;
    public static final int CURRENT = 2;

    private CanonicalFormat() {
    }

    public static String of(CustodyEvent e) {
        return switch (e.getCanonVersion()) {
            case LEGACY -> v1(e);
            case CURRENT -> v2(e);
            default -> throw new IllegalArgumentException("versão canônica desconhecida: " + e.getCanonVersion());
        };
    }

    static String v1(CustodyEvent e) {
        String temp = e.getTemperatureC() == null
                ? "NA"
                : e.getTemperatureC().setScale(1, RoundingMode.HALF_EVEN).toPlainString();
        return e.getSeq()
                + "|" + e.getActor().trim().toUpperCase(Locale.ROOT)
                + "|" + e.getAction()
                + "|" + e.getOccurredAt().truncatedTo(ChronoUnit.SECONDS)
                + "|" + temp;
    }

    static String v2(CustodyEvent e) {
        String temp = e.getTemperatureC() == null ? "NA" : e.getTemperatureC().stripTrailingZeros().toPlainString();
        StringBuilder sb = new StringBuilder();
        field(sb, Integer.toString(e.getSeq()));
        field(sb, e.getEventId());
        field(sb, e.getActor());
        field(sb, e.getAction());
        field(sb, e.getOccurredAt().truncatedTo(ChronoUnit.MICROS).toString());
        field(sb, temp);
        return sb.toString();
    }

    private static void field(StringBuilder sb, String value) {
        sb.append(value.length()).append(':').append(value);
    }
}
