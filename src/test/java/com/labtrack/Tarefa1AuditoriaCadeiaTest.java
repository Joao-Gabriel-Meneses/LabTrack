package com.labtrack;

import com.labtrack.domain.*;
import com.labtrack.service.ChainVerification;
import com.labtrack.service.ChainVerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa1AuditoriaCadeiaTest {
    @Autowired TestData data;
    @Autowired ChainVerificationService chains;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private List<String> ids(Sample s) {
        return data.chain(s).stream().map(CustodyEvent::getEventId).toList();
    }

    @Test
    void historicoCoerenteEhValido() {
        Sample s = data.sample("T1-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.SEQUENCIADA);
        assertEquals(ChainVerification.ok(ids(s)), chains.verify(s.getId()));
    }

    @Test
    void temperaturaAdulteradaOrfanizaODescendente() {
        Sample s = data.sample("T1-B", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        data.event(s, "lab", "TRANSPORTE", "2026-01-10T11:00:00Z", "4.0");
        List<String> all = ids(s);
        CustodyEvent e = data.chain(s).get(2);
        e.setTemperatureC(new BigDecimal("9.0"));
        data.events.save(e);
        assertEquals(ChainVerification.broken(3, "ORPHAN_EVENTS", all.subList(0, 2), all.subList(2, 3)),
                chains.verify(s.getId()));
    }

    @Test
    void ramoMaisLongoVence() {
        Sample s = data.bare("T1-C", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        CustodyEvent a1 = data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.event(s, "a2", "lab", "LEITURA", "2026-01-10T10:10:00Z", null);
        CustodyEvent b2 = data.replica(s, "b2", 2, a1.getHash(), "lab", "LEITURA", "2026-01-10T10:05:00Z", null);
        data.replica(s, "b3", 3, b2.getHash(), "lab", "LEITURA", "2026-01-10T10:06:00Z", null);
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("a1", "b2", "b3"), List.of("a2")),
                chains.verify(s.getId()));
    }

    @Test
    void statusPersistidoDiferenteDoHistorico() {
        Sample s = data.sample("T1-D", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        data.setStatus(s, SampleStatus.LAUDADA);
        assertEquals(ChainVerification.broken(2, "STATE_MISMATCH", ids(s), List.of()), chains.verify(s.getId()));
    }
}
