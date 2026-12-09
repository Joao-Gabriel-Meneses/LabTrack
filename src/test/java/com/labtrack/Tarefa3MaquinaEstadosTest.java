package com.labtrack;

import com.labtrack.domain.*;
import com.labtrack.exception.BusinessException;
import com.labtrack.service.SampleStateMachine;
import com.labtrack.service.TransitionRequest;
import com.labtrack.service.TransitionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa3MaquinaEstadosTest {
    @Autowired TestData data;
    @Autowired SampleStateMachine sm;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    @Test
    void transicaoERepeticaoIdempotente() {
        Sample s = data.sample("T3-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        TransitionRequest req = new TransitionRequest("OP-1", s.getId(), SampleStatus.RECEBIDA, "recepcao", false);

        assertEquals(new TransitionResult(s.getId(), SampleStatus.RECEBIDA, false), sm.transition(req));
        assertEquals(new TransitionResult(s.getId(), SampleStatus.RECEBIDA, true), sm.transition(req));
        assertEquals(2, data.chain(s).size());
    }

    @Test
    void guardFalso() {
        Sample s = data.sample("T3-B", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        data.event(s, "transporte", "TRANSPORTE", "2026-01-10T11:00:00Z", "9.5");
        BusinessException ex = assertThrows(BusinessException.class,
                () -> sm.transition(new TransitionRequest("OP-2", s.getId(), SampleStatus.RECEBIDA, "x", false)));
        assertEquals("GUARD_FAILED", ex.getCode());
    }

    @Test
    void expressaoComParentesesEPrecedencia() {
        data.guard(SampleStatus.CADASTRADA, SampleStatus.RECEBIDA, "NOT EMERGENCY AND (TRUE OR HAS_RUN_SLOT)");
        Sample s = data.sample("T3-C", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        assertEquals(SampleStatus.RECEBIDA,
                sm.transition(new TransitionRequest("OP-3", s.getId(), SampleStatus.RECEBIDA, "x", false)).status());
    }
}
