package com.labtrack.candidato;

import com.labtrack.TestData;
import com.labtrack.domain.ReagentLot;
import com.labtrack.domain.SampleStatus;
import com.labtrack.exception.BusinessException;
import com.labtrack.service.*;
import com.labtrack.util.FaultPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa4CandidatoTest {
    @Autowired TestData data;
    @Autowired ReagentReservationService service;
    @Autowired SampleStateMachine sm;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private static ReservationRequest req(String id, String run, Object... codeUnits) {
        List<ReservationRequest.Item> items = new ArrayList<>();
        for (int i = 0; i < codeUnits.length; i += 2) {
            items.add(new ReservationRequest.Item((String) codeUnits[i], (Integer) codeUnits[i + 1]));
        }
        return new ReservationRequest(id, run, items);
    }

    private static ReservationResult.Line line(String family, String lot, int units) {
        return new ReservationResult.Line(family, lot, units);
    }

    private String fail(ReservationRequest r) {
        return assertThrows(BusinessException.class, () -> service.reserve(r)).getCode();
    }

    @Test
    void precedenciaDasValidacoes() {
        assertEquals("REQUEST_ID_REQUIRED", fail(new ReservationRequest(" ", null, List.of())));
        assertEquals("RUN_CODE_REQUIRED", fail(new ReservationRequest("R", "", List.of())));
        assertEquals("EMPTY_REQUEST", fail(new ReservationRequest("R", "RUN", List.of())));
        assertEquals("INVALID_UNITS", fail(req("R", "RUN", "NAO-EXISTE", 1, "NAO-EXISTE", 0)));
        assertEquals("INVALID_UNITS", fail(new ReservationRequest("R", "RUN",
                Arrays.asList(new ReservationRequest.Item("FLOWCELL-R10", 1), new ReservationRequest.Item(" ", 1)))));
        assertEquals("DUPLICATE_ITEM", fail(req("R", "RUN", "NAO-EXISTE", 1, "NAO-EXISTE", 2)));
        assertEquals("REAGENT_NOT_FOUND", fail(req("R", "RUN", "FLOWCELL-R10", 1, "NAO-EXISTE", 2)));
        assertEquals("INSUFFICIENT_STOCK", fail(req("R", "RUN", "FLOWCELL-R10", 100)));
        assertTrue(data.reservations.findAll().isEmpty());
        assertTrue(data.operations.findByOperationId("R").isEmpty());
    }

    @Test
    void familiaInexistentePrecedeRepeticaoEReplayPrecedeEstoque() {
        ReservationRequest r = req("R-A", "RUN-A", "FLOWCELL-R10", 12);
        ReservationResult first = service.reserve(r);
        assertEquals(List.of(line("FLOWCELL-R10", "FC-1", 12)), first.lines());
        assertEquals(0, data.lotStock("FC-1"));
        assertEquals("REAGENT_NOT_FOUND", fail(req("R-A", "RUN-A", "FLOWCELL-R10", 12, "NAO-EXISTE", 1)));
        ReservationResult again = service.reserve(r);
        assertTrue(again.replayed());
        assertEquals(first.lines(), again.lines());
        assertEquals("R-A", again.requestId());
        assertEquals("RUN-A", again.runCode());
        assertEquals(0, data.lotStock("FC-1"));
    }

    @Test
    void custoMinimoDistribuiEntreLotesEFamilias() {
        ReservationResult r = service.reserve(req("R-B", "RUN-B", "KIT-LIG-SQK114", 35, "BEADS-AMPURE", 10));
        assertFalse(r.replayed());
        assertEquals(List.of(line("BEADS-AMPURE", "BD-1", 5), line("BEADS-AMPURE", "MIX-UNI", 5),
                line("KIT-LIG-SQK114", "LIG-A", 30), line("KIT-LIG-SQK114", "MIX-UNI", 5)), r.lines());
        Map<String, Integer> stocks = data.lotStocks();
        assertEquals(0, stocks.get("LIG-A"));
        assertEquals(20, stocks.get("LIG-B"));
        assertEquals(0, stocks.get("MIX-UNI"));
        assertEquals(75, stocks.get("BD-1"));
        assertEquals(4, data.reservations.findAll().size());
    }

    @Test
    void demandaMaiorQueLoteMaisBarato() {
        ReservationResult r = service.reserve(req("R-C", "RUN-C", "KIT-LIG-SQK114", 45));
        assertEquals(List.of(line("KIT-LIG-SQK114", "LIG-A", 30), line("KIT-LIG-SQK114", "LIG-B", 5),
                line("KIT-LIG-SQK114", "MIX-UNI", 10)), r.lines());
        assertEquals(15, data.lotStock("LIG-B"));
    }

    @Test
    void validadeConsideraADataAtual() {
        data.lots(new Object[]{"HOJE", 5, 0, "P"}, new Object[]{"ONTEM", 50, -1, "P"}, new Object[]{"AMANHA", 50, 1, "P"});
        assertEquals(List.of(line("P", "AMANHA", 2), line("P", "HOJE", 5)), service.reserve(req("R-D", "RUN-D", "P", 7)).lines());
        assertEquals(50, data.lotStock("ONTEM"));
        assertEquals("INSUFFICIENT_STOCK", fail(req("R-D2", "RUN-D", "P", 49)));
        assertEquals(48, data.lotStock("AMANHA"));
    }

    @Test
    void ordemDosItensNaoMudaAOperacao() {
        ReservationResult a = service.reserve(req("R-E", "RUN-E", "PRIMER-CHIKV-V3", 60, "FLOWCELL-R10", 2));
        assertEquals(List.of(line("FLOWCELL-R10", "FC-1", 2), line("PRIMER-CHIKV-V3", "PR-1", 10),
                line("PRIMER-CHIKV-V3", "PR-2", 50)), a.lines());
        ReservationResult b = service.reserve(req("R-E", "RUN-E", "FLOWCELL-R10", 2, "PRIMER-CHIKV-V3", 60));
        assertTrue(b.replayed());
        assertEquals(a.lines(), b.lines());
        assertEquals(140, data.lotStock("PR-1"));
        assertEquals(3, data.reservations.findAll().size());
    }

    @Test
    void replayIndependeDoEstoqueEValidadeAtuais() {
        ReservationResult a = service.reserve(req("R-F", "RUN-F", "FLOWCELL-R10", 3));
        data.tx.executeWithoutResult(st -> {
            ReagentLot lot = data.lots.findByCode("FC-1").orElseThrow();
            lot.setStockUnits(0);
            lot.setExpiresOn(data.today().minusDays(30));
        });
        ReservationResult b = service.reserve(req("R-F", "RUN-F", "FLOWCELL-R10", 3));
        assertTrue(b.replayed());
        assertEquals(a.lines(), b.lines());
        assertEquals(0, data.lotStock("FC-1"));
    }

    @Test
    void conflitosDeIdentificador() {
        service.reserve(req("R-G", "RUN-G", "FLOWCELL-R10", 3));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("R-G", "RUN-G", "FLOWCELL-R10", 4)));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("R-G", "RUN-OUTRA", "FLOWCELL-R10", 3)));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("R-G", "RUN-G", "FLOWCELL-R10", 3, "BEADS-AMPURE", 1)));
        assertEquals(9, data.lotStock("FC-1"));

        var s = data.sample("T4-S", com.labtrack.domain.Priority.ROTINA, com.labtrack.domain.Protocol.LIG,
                "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        sm.transition(new TransitionRequest("OP-T", s.getId(), SampleStatus.RECEBIDA, "x", false));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("OP-T", "RUN-G", "FLOWCELL-R10", 1)));
        assertEquals(9, data.lotStock("FC-1"));
    }

    @Test
    void falhasNaoConsomemIdentificador() {
        assertEquals("INSUFFICIENT_STOCK", fail(req("R-H", "RUN-H", "FLOWCELL-R10", 13)));
        assertEquals(List.of(line("FLOWCELL-R10", "FC-1", 12)), service.reserve(req("R-H", "RUN-H", "FLOWCELL-R10", 12)).lines());
    }

    @Test
    void falhaSimuladaNaoDeixaEfeitosParciais() {
        Map<String, Integer> before = data.lotStocks();
        ReservationRequest r = req("R-I", "RUN-I", "KIT-LIG-SQK114", 45, "FLOWCELL-R10", 2);
        data.faults.failOnCall("RESERVATION_LINE", 3);
        assertThrows(FaultPoint.SimulatedFailure.class, () -> service.reserve(r));
        assertEquals(before, data.lotStocks());
        assertTrue(data.reservations.findAll().isEmpty());
        assertTrue(data.operations.findByOperationId("R-I").isEmpty());

        ReservationResult ok = service.reserve(r);
        assertFalse(ok.replayed());
        assertEquals(4, ok.lines().size());
        assertEquals(10, data.lotStock("FC-1"));
    }

    @Test
    void chamadasSimultaneasComMesmoIdentificador() throws Exception {
        ReservationRequest r = req("R-J", "RUN-J", "FLOWCELL-R10", 5);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<ReservationResult>> fs = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            fs.add(pool.submit(() -> {
                start.await();
                return service.reserve(r);
            }));
        }
        start.countDown();
        int fresh = 0;
        for (Future<ReservationResult> f : fs) {
            ReservationResult res = f.get(60, TimeUnit.SECONDS);
            assertEquals(List.of(line("FLOWCELL-R10", "FC-1", 5)), res.lines());
            if (!res.replayed()) {
                fresh++;
            }
        }
        pool.shutdown();
        assertEquals(1, fresh);
        assertEquals(7, data.lotStock("FC-1"));
        assertEquals(1, data.reservations.findAll().size());
    }
}
