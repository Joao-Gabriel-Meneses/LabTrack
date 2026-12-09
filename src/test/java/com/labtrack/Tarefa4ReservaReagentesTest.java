package com.labtrack;

import com.labtrack.exception.BusinessException;
import com.labtrack.service.ReagentReservationService;
import com.labtrack.service.ReservationRequest;
import com.labtrack.service.ReservationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "labtrack.reagent.max-attempts=60")
@ActiveProfiles("test")
class Tarefa4ReservaReagentesTest {
    @Autowired TestData data;
    @Autowired ReagentReservationService service;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private static ReservationRequest req(String id, Object... codeUnits) {
        List<ReservationRequest.Item> items = new java.util.ArrayList<>();
        for (int i = 0; i < codeUnits.length; i += 2) {
            items.add(new ReservationRequest.Item((String) codeUnits[i], (Integer) codeUnits[i + 1]));
        }
        return new ReservationRequest(id, "RUN-X", items);
    }

    @Test
    void reservaMultiplaERepeticao() {
        ReservationResult r = service.reserve(req("REQ-1", "FLOWCELL-R10", 2, "BEADS-AMPURE", 10));
        assertFalse(r.replayed());
        assertEquals(List.of(new ReservationResult.Line("BEADS-AMPURE", "MIX-UNI", 10),
                new ReservationResult.Line("FLOWCELL-R10", "FC-1", 2)), r.lines());
        assertTrue(service.reserve(req("REQ-1", "BEADS-AMPURE", 10, "FLOWCELL-R10", 2)).replayed());
        assertEquals(10, data.lotStock("FC-1"));
        assertEquals(0, data.lotStock("MIX-UNI"));
        assertEquals(80, data.lotStock("BD-1"));
    }

    @Test
    void tudoOuNadaComLoteVencido() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.reserve(req("REQ-2", "BEADS-AMPURE", 10, "FLOWCELL-R10", 13)));
        assertEquals("INSUFFICIENT_STOCK", ex.getCode());
        assertEquals(10, data.lotStock("MIX-UNI"));
        assertEquals(5, data.lotStock("FC-OLD"));
    }

    @Test
    void custoMinimoEntreFamilias() {
        data.lots(new Object[]{"S", 10, 1, "P", "Q"}, new Object[]{"P1", 10, 50, "P"}, new Object[]{"Q1", 10, 100, "Q"});
        ReservationResult r = service.reserve(req("REQ-3", "P", 10, "Q", 10));
        assertEquals(List.of(new ReservationResult.Line("P", "P1", 10), new ReservationResult.Line("Q", "S", 10)), r.lines());
    }

    @Test
    void concorrenciaBasica() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(6);
        AtomicInteger ok = new AtomicInteger();
        List<Future<?>> fs = new java.util.ArrayList<>();
        for (int i = 0; i < 6; i++) {
            final int n = i;
            fs.add(pool.submit(() -> {
                try {
                    service.reserve(req("C-" + n, "FLOWCELL-R10", 3));
                    ok.incrementAndGet();
                } catch (BusinessException ignored) {
                }
            }));
        }
        for (Future<?> f : fs) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();
        assertEquals(4, ok.get());
        assertEquals(0, data.lotStock("FC-1"));
    }
}
