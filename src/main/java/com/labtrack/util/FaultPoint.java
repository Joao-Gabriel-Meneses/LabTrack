package com.labtrack.util;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class FaultPoint {
    private final Map<String, AtomicInteger> calls = new ConcurrentHashMap<>();
    private final Map<String, Integer> failAt = new ConcurrentHashMap<>();

    public void check(String point) {
        int n = calls.computeIfAbsent(point, k -> new AtomicInteger()).incrementAndGet();
        Integer target = failAt.get(point);
        if (target != null && target == n) {
            throw new SimulatedFailure(point + "#" + n);
        }
    }

    public void failOnCall(String point, int nth) {
        calls.put(point, new AtomicInteger());
        failAt.put(point, nth);
    }

    public void reset() {
        calls.clear();
        failAt.clear();
    }

    public static class SimulatedFailure extends RuntimeException {
        public SimulatedFailure(String where) {
            super("falha simulada em " + where);
        }
    }
}
