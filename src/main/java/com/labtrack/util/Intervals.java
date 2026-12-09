package com.labtrack.util;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

public final class Intervals {
    private Intervals() {
    }

    public record Span(Instant start, Instant end) {
        public Span {
            if (end.isBefore(start)) {
                throw new IllegalArgumentException("fim antes do início");
            }
        }

        public Duration length() {
            return Duration.between(start, end);
        }

        public boolean isEmpty() {
            return !end.isAfter(start);
        }
    }

    public static Optional<Span> intersect(Span a, Span b) {
        Instant s = a.start().isAfter(b.start()) ? a.start() : b.start();
        Instant e = a.end().isBefore(b.end()) ? a.end() : b.end();
        return e.isAfter(s) ? Optional.of(new Span(s, e)) : Optional.empty();
    }

    public static Duration total(Collection<Span> spans) {
        Duration d = Duration.ZERO;
        for (Span s : spans) {
            d = d.plus(s.length());
        }
        return d;
    }
}
