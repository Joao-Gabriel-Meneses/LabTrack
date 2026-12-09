package com.labtrack.candidato;

import com.labtrack.TestData;
import com.labtrack.domain.*;
import com.labtrack.service.ChainAuditor;
import com.labtrack.service.ChainVerification;
import com.labtrack.service.ChainVerificationService;
import com.labtrack.service.CustodyLedger;
import com.labtrack.service.TransitionPolicy;
import com.labtrack.util.CanonicalFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa1CandidatoTest {
    @Autowired TestData data;
    @Autowired ChainVerificationService chains;
    @Autowired ChainAuditor auditor;
    @Autowired CustodyLedger ledger;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private List<String> ids(Sample s) {
        return data.chain(s).stream().map(CustodyEvent::getEventId).toList();
    }

    private TransitionPolicy policy() {
        return TransitionPolicy.from(data.transitions.findAll());
    }

    private Sample fresh(Sample s) {
        return data.samples.findById(s.getId()).orElseThrow();
    }

    private static CustodyEvent mk(Sample s, int seq, String id, String prev, String action, Instant at, String temp) {
        CustodyEvent e = new CustodyEvent(s, seq, id, CanonicalFormat.CURRENT, "ator", action, at,
                temp == null ? null : new BigDecimal(temp));
        e.setPrevHash(prev);
        e.setHash(CustodyLedger.chainHash(prev, e));
        return e;
    }

    private static Sample memSample(String code, SampleStatus status) {
        return new Sample(code, Priority.ROTINA, Protocol.LIG, Instant.parse("2026-01-01T00:00:00Z"), null, status);
    }

    private static void assertBroken(ChainVerification v, int seq, String reason, List<String> canonical,
                                     Collection<String> orphans) {
        assertFalse(v.valid());
        assertEquals(seq, v.firstBrokenSeq());
        assertEquals(reason, v.reason());
        assertEquals(canonical, v.canonicalEventIds());
        assertEquals(orphans.size(), v.orphanEventIds().size());
        assertEquals(new HashSet<>(orphans), new HashSet<>(v.orphanEventIds()));
    }

    @Test
    void historicoComFormatosLegadoEAtualEhValido() {
        Sample s = data.bare("C1-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        data.legacy(s, "L1", " recepcao ", "CADASTRO", "2026-01-10T10:00:00.700Z", "4.25");
        data.legacy(s, "L2", "sistema", "TRANSPORTE", "2026-01-10T10:20:00Z", null);
        data.event(s, "E3", "rec", "STATUS:RECEBIDA", "2026-01-10T10:50:00Z", "4.10");
        assertEquals(ChainVerification.ok(List.of("L1", "L2", "E3")), chains.verify(s.getId()));
    }

    @Test
    void historicoValidoComCheckpointAlcancado() {
        Sample s = data.sample("C1-B", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.ALOCADA);
        data.anchor(s);
        assertEquals(ChainVerification.ok(ids(s)), chains.verify(s.getId()));
        data.event(s, "lab", "LEITURA", "2026-01-10T12:00:00Z", "4.0");
        assertEquals(ChainVerification.ok(ids(s)), chains.verify(s.getId()));
    }

    @Test
    void adulteracaoNoMeioOrfanizaOsDescendentes() {
        Sample s = data.sample("C1-C", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.ALOCADA);
        data.event(s, "lab", "LEITURA", "2026-01-10T12:00:00Z", "4.0");
        List<String> all = ids(s);
        CustodyEvent e = data.chain(s).get(1);
        e.setActor("intruso");
        data.events.save(e);
        assertBroken(chains.verify(s.getId()), 2, "ORPHAN_EVENTS", all.subList(0, 1), all.subList(1, all.size()));
    }

    @Test
    void sequenciaComSaltoEhOrfa() {
        Sample s = data.bare("C1-D", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        CustodyEvent a1 = data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.replica(s, "x3", 3, a1.getHash(), "lab", "LEITURA", "2026-01-10T10:05:00Z", null);
        assertEquals(ChainVerification.broken(3, "ORPHAN_EVENTS", List.of("a1"), List.of("x3")), chains.verify(s.getId()));
    }

    @Test
    void identificadorRepetidoNoHistoricoEhOrfao() {
        Sample s = data.bare("C1-E", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        data.event(s, "dup", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.event(s, "dup", "lab", "LEITURA", "2026-01-10T10:05:00Z", null);
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("dup"), List.of("dup")), chains.verify(s.getId()));
    }

    @Test
    void statusDesconhecidoEhOrfao() {
        Sample s = data.bare("C1-F", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.event(s, "a2", "rec", "STATUS:PERDIDA", "2026-01-10T10:05:00Z", null);
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("a1"), List.of("a2")), chains.verify(s.getId()));
    }

    @Test
    void transicaoProibidaEhOrfaEPoliticaSemReavaliarGuarda() {
        Sample s = data.bare("C1-G", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.LAUDADA);
        data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.event(s, "a2", "med", "STATUS:LAUDADA", "2026-01-10T10:05:00Z", null);
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("a1"), List.of("a2")), chains.verify(s.getId()));

        data.guard(SampleStatus.RECEBIDA, SampleStatus.LAUDADA, "NOT TRUE");
        assertEquals(ChainVerification.ok(List.of("a1", "a2")), chains.verify(s.getId()));
    }

    @Test
    void primeiroStatusPrecisaPartirDeCadastrada() {
        Sample s = data.bare("C1-H", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.ALOCADA);
        data.event(s, "a1", "x", "STATUS:ALOCADA", "2026-01-10T10:00:00Z", null);
        assertEquals(ChainVerification.broken(1, "ORPHAN_EVENTS", List.of(), List.of("a1")), chains.verify(s.getId()));
    }

    @Test
    void empateDeComprimentoEscolheMenorParLexicografico() {
        Sample s = data.bare("C1-I", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        CustodyEvent a1 = data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.replica(s, "c2", 2, a1.getHash(), "lab", "LEITURA", "2026-01-10T10:05:00Z", null);
        data.replica(s, "b2", 2, a1.getHash(), "lab", "LEITURA", "2026-01-10T10:06:00Z", null);
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("a1", "b2"), List.of("c2")), chains.verify(s.getId()));
    }

    @Test
    void checkpointForcaRamoMaisCurto() {
        Sample s = data.bare("C1-J", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        CustodyEvent a1 = data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.event(s, "a2", "lab", "LEITURA", "2026-01-10T10:10:00Z", null);
        data.anchor(s);
        CustodyEvent b2 = data.replica(s, "b2", 2, a1.getHash(), "lab", "LEITURA", "2026-01-10T10:05:00Z", null);
        data.replica(s, "b3", 3, b2.getHash(), "lab", "LEITURA", "2026-01-10T10:06:00Z", null);
        assertBroken(chains.verify(s.getId()), 2, "ORPHAN_EVENTS", List.of("a1", "a2"), List.of("b2", "b3"));
    }

    @Test
    void reescritaCompletaNaoAlcancaCheckpoint() {
        Sample s = data.sample("C1-K", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.ALOCADA);
        data.anchor(s);
        List<String> all = ids(s);
        data.tx.executeWithoutResult(st -> {
            String prev = ledger.genesisHash(fresh(s));
            for (CustodyEvent e : data.events.findBySampleIdOrderBySeqAsc(s.getId())) {
                if (e.getSeq() == 2) {
                    e.setActor("outro");
                }
                e.setPrevHash(prev);
                e.setHash(CustodyLedger.chainHash(prev, e));
                prev = e.getHash();
            }
        });
        assertBroken(chains.verify(s.getId()), all.size(), "CHECKPOINT_UNREACHABLE", List.of(), all);
    }

    @Test
    void orfaosTemPrecedenciaSobreDivergenciaDeEstado() {
        Sample s = data.sample("C1-L", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        data.event(s, "lab", "LEITURA", "2026-01-10T12:00:00Z", "4.0");
        List<String> all = ids(s);
        data.setStatus(s, SampleStatus.DESCARTADA);
        CustodyEvent e = data.chain(s).get(2);
        e.setTemperatureC(new BigDecimal("2.0"));
        data.events.save(e);
        assertEquals(ChainVerification.broken(3, "ORPHAN_EVENTS", all.subList(0, 2), all.subList(2, 3)), chains.verify(s.getId()));
    }

    @Test
    void divergenciaDeEstadoApontaComprimentoDoHistorico() {
        Sample s = data.sample("C1-M", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.SEQUENCIADA);
        data.setStatus(s, SampleStatus.ALOCADA);
        assertEquals(ChainVerification.broken(4, "STATE_MISMATCH", ids(s), List.of()), chains.verify(s.getId()));
    }

    @Test
    void copiasSaoIgnoradasEOrdemDeEntradaNaoImporta() {
        Sample s = data.bare("C1-N", Priority.ROTINA, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        CustodyEvent a1 = data.event(s, "a1", "rec", "STATUS:RECEBIDA", "2026-01-10T10:00:00Z", null);
        data.event(s, "a2", "lab", "LEITURA", "2026-01-10T10:10:00Z", null);
        CustodyEvent b2 = data.replica(s, "b2", 2, a1.getHash(), "lab", "LEITURA", "2026-01-10T10:05:00Z", null);
        data.replica(s, "b3", 3, b2.getHash(), "lab", "LEITURA", "2026-01-10T10:06:00Z", null);
        Sample sample = fresh(s);
        List<CustodyEvent> events = new ArrayList<>(data.chain(s));
        events.addAll(data.chain(s));
        ChainVerification expected = ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("a1", "b2", "b3"), List.of("a2"));
        for (int seed = 1; seed <= 5; seed++) {
            List<CustodyEvent> shuffled = new ArrayList<>(events);
            Collections.shuffle(shuffled, new Random(seed));
            assertEquals(expected, auditor.audit(sample, shuffled, null, policy()));
        }
    }

    @Test
    void primeiraOcorrenciaDeUmaCopiaPrevalece() {
        Sample s = memSample("MEM-COPIA", SampleStatus.RECEBIDA);
        String g = ledger.genesisHash(s);
        CustodyEvent e1 = mk(s, 1, "e1", g, "STATUS:RECEBIDA", Instant.parse("2026-01-10T10:00:00Z"), null);
        CustodyEvent e2 = mk(s, 2, "e2", e1.getHash(), "LEITURA", Instant.parse("2026-01-10T10:05:00Z"), "4.0");
        CustodyEvent forged = mk(s, 2, "e2", e1.getHash(), "LEITURA", Instant.parse("2026-01-10T10:05:00Z"), "4.0");
        forged.setTemperatureC(new BigDecimal("9.9"));
        TransitionPolicy p = policy();
        assertEquals(ChainVerification.ok(List.of("e1", "e2")), auditor.audit(s, List.of(e1, e2, forged), null, p));
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("e1"), List.of("e2")),
                auditor.audit(s, List.of(e1, forged, e2), null, p));
    }

    @Test
    void ordemCronologicaUsaPrecisaoIntegral() {
        Sample s = memSample("MEM-NANO", SampleStatus.RECEBIDA);
        String g = ledger.genesisHash(s);
        CustodyEvent e1 = mk(s, 1, "e1", g, "STATUS:RECEBIDA", Instant.parse("2026-01-10T10:00:00.000000500Z"), null);
        CustodyEvent e2 = mk(s, 2, "e2", e1.getHash(), "LEITURA", Instant.parse("2026-01-10T10:00:00.000000100Z"), null);
        CustodyEvent e2b = mk(s, 2, "e2b", e1.getHash(), "LEITURA", Instant.parse("2026-01-10T10:00:00.000000500Z"), null);
        TransitionPolicy p = policy();
        assertEquals(ChainVerification.broken(2, "ORPHAN_EVENTS", List.of("e1"), List.of("e2")),
                auditor.audit(s, List.of(e1, e2), null, p));
        assertEquals(ChainVerification.ok(List.of("e1", "e2b")), auditor.audit(s, List.of(e1, e2b), null, p));
    }

    @Test
    void auditoriaNaoAlteraEntrada() {
        Sample s = memSample("MEM-IMUT", SampleStatus.RECEBIDA);
        String g = ledger.genesisHash(s);
        CustodyEvent e1 = mk(s, 1, "e1", g, "STATUS:RECEBIDA", Instant.parse("2026-01-10T10:00:00Z"), null);
        CustodyEvent e2 = mk(s, 2, "e2", e1.getHash(), "LEITURA", Instant.parse("2026-01-10T10:05:00Z"), null);
        List<CustodyEvent> input = new ArrayList<>(List.of(e2, e1));
        assertEquals(ChainVerification.ok(List.of("e1", "e2")), auditor.audit(s, input, null, policy()));
        assertEquals(List.of(e2, e1), input);
        assertEquals(2, e2.getSeq());
        assertEquals(e1.getHash(), e2.getPrevHash());
    }

    @Test
    void cadeiaLongaEmTempoHabil() {
        Sample s = memSample("MEM-LONGA", SampleStatus.RECEBIDA);
        String prev = ledger.genesisHash(s);
        Instant t = Instant.parse("2026-01-10T10:00:00Z");
        List<CustodyEvent> events = new ArrayList<>(100_000);
        List<String> expected = new ArrayList<>(100_000);
        for (int i = 1; i <= 100_000; i++) {
            CustodyEvent e = mk(s, i, "ev-" + i, prev, i == 1 ? "STATUS:RECEBIDA" : "LEITURA", t.plusSeconds(i), null);
            events.add(e);
            expected.add(e.getEventId());
            prev = e.getHash();
        }
        TransitionPolicy p = policy();
        long start = System.nanoTime();
        ChainVerification v = auditor.audit(s, events, null, p);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertEquals(ChainVerification.ok(expected), v);
        assertTrue(elapsedMs < 15_000, "auditoria levou " + elapsedMs + " ms");
    }
}
