package com.labtrack.candidato;

import com.labtrack.TestData;
import com.labtrack.domain.*;
import com.labtrack.exception.BusinessException;
import com.labtrack.exception.NotFoundException;
import com.labtrack.service.*;
import com.labtrack.util.FaultPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa3CandidatoTest {
    @Autowired TestData data;
    @Autowired SampleStateMachine sm;
    @Autowired ReagentReservationService reservations;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private Sample cadastrada(String code) {
        return data.sample(code, Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
    }

    private String fail(TransitionRequest req) {
        return assertThrows(BusinessException.class, () -> sm.transition(req)).getCode();
    }

    private static TransitionRequest req(String op, Long id, SampleStatus target, String actor, boolean emergency) {
        return new TransitionRequest(op, id, target, actor, emergency);
    }

    @Test
    void precedenciaDasValidacoesDeFormatoEExistencia() {
        assertEquals("OPERATION_ID_REQUIRED", fail(req(null, 999L, null, null, false)));
        assertEquals("OPERATION_ID_REQUIRED", fail(req("  ", 999L, null, null, false)));
        assertEquals("ACTOR_REQUIRED", fail(req("OP", 999L, null, null, false)));
        assertEquals("ACTOR_REQUIRED", fail(req("OP", 999L, null, " \t", false)));
        assertEquals("TRANSITION_NOT_ALLOWED", fail(req("OP", 999L, null, "x", false)));
        assertThrows(NotFoundException.class, () -> sm.transition(req("OP", 999_999L, SampleStatus.RECEBIDA, "x", false)));
    }

    @Test
    void amostraInexistentePrecedeIdempotencia() {
        Sample s = cadastrada("T3C-A");
        sm.transition(req("OP-A", s.getId(), SampleStatus.RECEBIDA, "x", false));
        assertThrows(NotFoundException.class, () -> sm.transition(req("OP-A", 999_999L, SampleStatus.RECEBIDA, "x", false)));
    }

    @Test
    void efeitosDeUmaTransicaoBemSucedida() {
        Sample s = cadastrada("T3C-B");
        TransitionResult r = sm.transition(req("OP-B", s.getId(), SampleStatus.RECEBIDA, "recepcao", false));
        assertEquals(new TransitionResult(s.getId(), SampleStatus.RECEBIDA, false), r);
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(s));
        List<CustodyEvent> chain = data.chain(s);
        assertEquals(2, chain.size());
        assertEquals("STATUS:RECEBIDA", chain.get(1).getAction());
        assertEquals("recepcao", chain.get(1).getActor());
        assertTrue(data.operations.findByOperationId("OP-B").isPresent());
    }

    @Test
    void repeticaoIgnoraEstadoAtual() {
        Sample s = cadastrada("T3C-C");
        TransitionRequest first = req("OP-C1", s.getId(), SampleStatus.RECEBIDA, "x", false);
        sm.transition(first);
        assertEquals(new TransitionResult(s.getId(), SampleStatus.DESCARTADA, false),
                sm.transition(req("OP-C2", s.getId(), SampleStatus.DESCARTADA, "x", false)));
        assertEquals(new TransitionResult(s.getId(), SampleStatus.RECEBIDA, true), sm.transition(first));
        assertEquals(SampleStatus.DESCARTADA, data.statusOf(s));
        assertEquals(3, data.chain(s).size());
    }

    @Test
    void reutilizacaoComConteudoDiferenteEhConflito() {
        Sample s = cadastrada("T3C-D");
        Sample outra = cadastrada("T3C-D2");
        sm.transition(req("OP-D", s.getId(), SampleStatus.RECEBIDA, "x", false));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("OP-D", s.getId(), SampleStatus.DESCARTADA, "x", false)));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("OP-D", s.getId(), SampleStatus.RECEBIDA, "y", false)));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("OP-D", s.getId(), SampleStatus.RECEBIDA, "x", true)));
        assertEquals("OPERATION_ID_CONFLICT", fail(req("OP-D", outra.getId(), SampleStatus.RECEBIDA, "x", false)));
        assertEquals(SampleStatus.CADASTRADA, data.statusOf(outra));
        assertEquals(2, data.chain(s).size());
    }

    @Test
    void identificadorUsadoPorReservaEhConflito() {
        reservations.reserve(new ReservationRequest("COMPARTILHADO", "RUN-X", List.of(new ReservationRequest.Item("FLOWCELL-R10", 1))));
        Sample s = cadastrada("T3C-E");
        assertEquals("OPERATION_ID_CONFLICT", fail(req("COMPARTILHADO", s.getId(), SampleStatus.RECEBIDA, "x", false)));
        assertEquals(SampleStatus.CADASTRADA, data.statusOf(s));
    }

    @Test
    void transicaoInexistenteNaPolitica() {
        Sample s = cadastrada("T3C-F");
        data.guard(SampleStatus.CADASTRADA, SampleStatus.RECEBIDA, "TRUE AND");
        assertEquals("TRANSITION_NOT_ALLOWED", fail(req("OP-F", s.getId(), SampleStatus.ALOCADA, "x", false)));
        assertEquals("INVALID_GUARD", fail(req("OP-F", s.getId(), SampleStatus.RECEBIDA, "x", false)));

        data.tx.executeWithoutResult(st -> data.transitions
                .findByFromStatusAndToStatus(SampleStatus.CADASTRADA, SampleStatus.DESCARTADA)
                .ifPresent(data.transitions::delete));
        assertEquals("TRANSITION_NOT_ALLOWED", fail(req("OP-F", s.getId(), SampleStatus.DESCARTADA, "x", false)));
        data.guard(SampleStatus.CADASTRADA, SampleStatus.ALOCADA, "TRUE");
        assertEquals(SampleStatus.ALOCADA, sm.transition(req("OP-F", s.getId(), SampleStatus.ALOCADA, "x", false)).status());
    }

    @Test
    void expressoesInvalidas() {
        Sample s = cadastrada("T3C-G");
        List<String> invalidas = List.of("", "   ", "\t", "TRUE AND", "AND TRUE", "true", "True", "FOO", "(TRUE",
                "TRUE)", "TRUE OR OR TRUE", "()", "NOT", "TRUE TRUE", "TRUE OR FOO", "NOT TRUE AND FOO",
                "TRUE && TRUE", "TRUE1", "TRUE OR (EMERGENCY", "(TRUE))", "TRUE NOT", "TRUE OR not TRUE");
        for (String expr : invalidas) {
            data.guard(SampleStatus.CADASTRADA, SampleStatus.RECEBIDA, expr);
            assertEquals("INVALID_GUARD", fail(req("OP-G", s.getId(), SampleStatus.RECEBIDA, "x", false)), "expressão: [" + expr + "]");
        }
        assertEquals(SampleStatus.CADASTRADA, data.statusOf(s));
        assertEquals(1, data.chain(s).size());
        assertTrue(data.operations.findByOperationId("OP-G").isEmpty());
    }

    private SampleStatus avalia(String expr, boolean emergency) {
        Sample s = cadastrada("T3C-H-" + System.nanoTime());
        data.guard(SampleStatus.CADASTRADA, SampleStatus.RECEBIDA, expr);
        try {
            return sm.transition(req("OP-H-" + System.nanoTime(), s.getId(), SampleStatus.RECEBIDA, "x", emergency)).status();
        } catch (BusinessException e) {
            assertEquals("GUARD_FAILED", e.getCode(), "expressão: [" + expr + "]");
            return null;
        }
    }

    @Test
    void precedenciaEAgrupamento() {
        assertEquals(SampleStatus.RECEBIDA, avalia("NOT TRUE OR TRUE", false));
        assertEquals(SampleStatus.RECEBIDA, avalia("TRUE OR TRUE AND NOT TRUE", false));
        assertEquals(SampleStatus.RECEBIDA, avalia("EMERGENCY OR TRUE AND HAS_RUN_SLOT", true));
        assertNull(avalia("(EMERGENCY OR TRUE) AND HAS_RUN_SLOT", true));
        assertNull(avalia("NOT (TRUE OR TRUE)", false));
        assertNull(avalia("NOT TRUE AND TRUE", false));
        assertEquals(SampleStatus.RECEBIDA, avalia("(EMERGENCY)AND(TRUE)", true));
        assertNull(avalia("(EMERGENCY)AND(TRUE)", false));
        assertEquals(SampleStatus.RECEBIDA, avalia("TRUE\tAND\t( HAS_RUN_SLOT OR\tEMERGENCY )", true));
        assertEquals(SampleStatus.RECEBIDA, avalia("NOT EMERGENCY AND EMERGENCY OR TRUE", false));
        assertNull(avalia("NOT HAS_RUN_SLOT AND NOT TRUE", false));
        assertEquals(SampleStatus.RECEBIDA, avalia("((TRUE))", false));
    }

    @Test
    void guardaFalsaNaoConsomeIdentificadorEPoliticaMudaEmTempoReal() {
        Sample s = cadastrada("T3C-I");
        data.guard(SampleStatus.CADASTRADA, SampleStatus.RECEBIDA, "NOT TRUE");
        assertEquals("GUARD_FAILED", fail(req("OP-I", s.getId(), SampleStatus.RECEBIDA, "x", false)));
        assertEquals(1, data.chain(s).size());
        assertTrue(data.operations.findByOperationId("OP-I").isEmpty());

        data.guard(SampleStatus.CADASTRADA, SampleStatus.RECEBIDA, "EMERGENCY");
        assertEquals(new TransitionResult(s.getId(), SampleStatus.RECEBIDA, false),
                sm.transition(req("OP-I", s.getId(), SampleStatus.RECEBIDA, "y", true)));
    }

    @Test
    void falhaSimuladaEhPropagadaSemEfeitos() {
        Sample s = cadastrada("T3C-J");
        TransitionRequest r = req("OP-J", s.getId(), SampleStatus.RECEBIDA, "x", false);
        data.faults.failOnCall("LEDGER_APPEND", 1);
        assertThrows(FaultPoint.SimulatedFailure.class, () -> sm.transition(r));
        assertEquals(SampleStatus.CADASTRADA, data.statusOf(s));
        assertEquals(1, data.chain(s).size());
        assertTrue(data.operations.findByOperationId("OP-J").isEmpty());

        assertEquals(new TransitionResult(s.getId(), SampleStatus.RECEBIDA, false), sm.transition(r));
        assertEquals(2, data.chain(s).size());
    }

    @Test
    void concorrenciaComMesmoIdentificador() throws Exception {
        Sample s = cadastrada("T3C-K");
        TransitionRequest r = req("OP-K", s.getId(), SampleStatus.RECEBIDA, "x", false);
        List<TransitionResult> results = runConcurrently(6, i -> sm.transition(r));
        assertEquals(1, results.stream().filter(t -> !t.replayed()).count());
        assertEquals(6, results.size());
        results.forEach(t -> assertEquals(SampleStatus.RECEBIDA, t.status()));
        assertEquals(2, data.chain(s).size());
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(s));
    }

    @Test
    void concorrenciaSobreMesmaAmostra() throws Exception {
        Sample s = cadastrada("T3C-L");
        AtomicInteger notAllowed = new AtomicInteger();
        List<TransitionResult> results = runConcurrently(6, i -> {
            try {
                return sm.transition(req("OP-L-" + i, s.getId(), SampleStatus.RECEBIDA, "x", false));
            } catch (BusinessException e) {
                assertEquals("TRANSITION_NOT_ALLOWED", e.getCode());
                notAllowed.incrementAndGet();
                return null;
            }
        });
        assertEquals(1, results.size());
        assertEquals(5, notAllowed.get());
        assertEquals(2, data.chain(s).size());
    }

    private <T> List<T> runConcurrently(int n, java.util.function.IntFunction<T> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            final int k = i;
            futures.add(pool.submit(() -> {
                start.await();
                return task.apply(k);
            }));
        }
        start.countDown();
        List<T> out = new ArrayList<>();
        for (Future<T> f : futures) {
            T v = f.get(60, TimeUnit.SECONDS);
            if (v != null) {
                out.add(v);
            }
        }
        pool.shutdown();
        return out;
    }
}
