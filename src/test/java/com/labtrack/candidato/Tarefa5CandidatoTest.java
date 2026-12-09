package com.labtrack.candidato;

import com.labtrack.TestData;
import com.labtrack.domain.*;
import com.labtrack.exception.BusinessException;
import com.labtrack.service.CustodyLedger;
import com.labtrack.service.LabTurnaround;
import com.labtrack.service.TurnaroundReportService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa5CandidatoTest {
    @Autowired TestData data;
    @Autowired TurnaroundReportService service;
    @Autowired CustodyLedger ledger;
    @Autowired EntityManagerFactory emf;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private Sample laudada(String code, String lab, String recebidaUtc, String laudadaUtc) {
        Sample s = data.bare(code, Priority.ROTINA, Protocol.LIG, "2026-01-01T00:00:00Z", lab, SampleStatus.CADASTRADA);
        data.event(s, "r", "STATUS:RECEBIDA", recebidaUtc, null);
        data.event(s, "a", "STATUS:ALOCADA", recebidaUtc, null);
        data.event(s, "q", "STATUS:SEQUENCIADA", recebidaUtc, null);
        data.event(s, "m", "STATUS:LAUDADA", laudadaUtc, null);
        data.setStatus(s, SampleStatus.LAUDADA);
        return s;
    }

    private static LocalDate d(String iso) {
        return LocalDate.parse(iso);
    }

    private List<LabTurnaround> report(String from, String to) {
        return service.report(d(from), d(to));
    }

    @Test
    void intervaloInvalido() {
        for (LocalDate[] range : new LocalDate[][]{{null, d("2026-12-01")}, {d("2026-12-01"), null},
                {null, null}, {d("2026-12-02"), d("2026-12-01")}}) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.report(range[0], range[1]));
            assertEquals("INVALID_RANGE", ex.getCode());
        }
    }

    @Test
    void semAmostrasElegiveisDevolveListaVazia() {
        laudada("T5C-V", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T18:00:00Z");
        assertEquals(List.of(), report("2026-12-02", "2026-12-31"));
        assertEquals(List.of(), report("2026-11-01", "2026-11-30"));
    }

    @Test
    void fimDeSemanaNaoConta() {
        laudada("T5C-W", "LACEN-BA", "2026-12-04T20:00:00Z", "2026-12-07T12:00:00Z");
        assertEquals(List.of(new LabTurnaround("LACEN-BA", 1, 120, 120, 1)), report("2026-12-07", "2026-12-07"));
    }

    @Test
    void feriadosDoLaboratorioEGlobais() {
        laudada("T5C-H1", "LACEN-BA", "2026-12-07T20:00:00Z", "2026-12-09T12:00:00Z");
        laudada("T5C-H2", "UNEB-LAB", "2026-12-07T20:00:00Z", "2026-12-09T13:00:00Z");
        laudada("T5C-H3", "FIOCRUZ-BA", "2026-12-24T21:00:00Z", "2026-12-28T11:00:00Z");
        assertEquals(List.of(new LabTurnaround("LACEN-BA", 1, 120, 120, 1), new LabTurnaround("UNEB-LAB", 1, 570, 570, 1)),
                report("2026-12-09", "2026-12-09"));
        assertEquals(List.of(new LabTurnaround("FIOCRUZ-BA", 1, 120, 120, 1)), report("2026-12-28", "2026-12-28"));
    }

    @Test
    void inclusaoPelaDataLocalDoLaudoComDatasInclusivas() {
        laudada("T5C-L", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-02T01:00:00Z");
        List<LabTurnaround> expected = List.of(new LabTurnaround("LACEN-BA", 1, 480, 480, 1));
        assertEquals(expected, report("2026-12-01", "2026-12-01"));
        assertEquals(expected, report("2026-11-30", "2026-12-01"));
        assertEquals(List.of(), report("2026-12-02", "2026-12-02"));
    }

    @Test
    void suspensoesSoDescontamExpedienteDentroDoIntervalo() {
        Sample a = laudada("T5C-S1", "FIOCRUZ-BA", "2026-12-01T11:00:00Z", "2026-12-01T21:00:00Z");
        data.suspension(a, "2026-12-01T22:00:00Z", "2026-12-01T23:30:00Z");
        data.suspension(a, "2026-12-01T10:00:00Z", "2026-12-01T11:00:00Z");
        Sample b = laudada("T5C-S2", "FIOCRUZ-BA", "2026-12-01T11:00:00Z", "2026-12-01T21:00:00Z");
        data.suspension(b, "2026-12-01T10:30:00Z", "2026-12-01T11:30:00Z");
        data.suspension(b, "2026-12-01T11:10:00Z", "2026-12-01T11:20:00Z");
        assertEquals(List.of(new LabTurnaround("FIOCRUZ-BA", 2, 570, 600, 2)), report("2026-12-01", "2026-12-01"));
    }

    @Test
    void truncamentoApenasNoTotal() {
        laudada("T5C-T", "LACEN-BA", "2026-12-01T14:59:30Z", "2026-12-01T16:00:30Z");
        assertEquals(List.of(new LabTurnaround("LACEN-BA", 1, 1, 1, 1)), report("2026-12-01", "2026-12-01"));
    }

    @Test
    void percentisPorPostoMaisProximoESla() {
        data.tx.executeWithoutResult(st -> data.calendars.findByLaboratoryCode("LACEN-BA").orElseThrow().setSlaMinutes(50));
        int[] minutes = {70, 10, 100, 40, 20, 90, 30, 60, 50, 80};
        for (int i = 0; i < minutes.length; i++) {
            Instant start = Instant.parse("2026-12-01T12:00:00Z");
            laudada("T5C-P" + i, "LACEN-BA", start.toString(), start.plusSeconds(60L * minutes[i]).toString());
        }
        for (int m : new int[]{30, 10, 20}) {
            Instant start = Instant.parse("2026-12-02T12:00:00Z");
            laudada("T5C-Q" + m, "FIOCRUZ-BA", start.toString(), start.plusSeconds(60L * m).toString());
        }
        laudada("T5C-UK", "UK-PARTNER", "2026-12-01T10:00:00Z", "2026-12-01T18:00:01Z");
        assertEquals(List.of(new LabTurnaround("FIOCRUZ-BA", 3, 20, 30, 3),
                        new LabTurnaround("LACEN-BA", 10, 50, 90, 5),
                        new LabTurnaround("UK-PARTNER", 1, 420, 420, 1)),
                report("2026-12-01", "2026-12-31"));
    }

    @Test
    void historicosReprovadosNaAuditoriaSaoExcluidos() {
        laudada("T5C-OK", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T13:00:00Z");

        Sample tampered = laudada("T5C-X1", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T13:00:00Z");
        CustodyEvent e = data.chain(tampered).get(0);
        e.setActor("outro");
        data.events.save(e);

        Sample mismatch = laudada("T5C-X2", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T13:00:00Z");
        data.setStatus(mismatch, SampleStatus.DESCARTADA);

        Sample rewritten = laudada("T5C-X3", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T13:00:00Z");
        data.anchor(rewritten);
        data.tx.executeWithoutResult(st -> {
            String prev = ledger.genesisHash(data.samples.findById(rewritten.getId()).orElseThrow());
            for (CustodyEvent ev : data.events.findBySampleIdOrderBySeqAsc(rewritten.getId())) {
                if (ev.getSeq() == 2) {
                    ev.setActor("outro");
                }
                ev.setPrevHash(prev);
                ev.setHash(CustodyLedger.chainHash(prev, ev));
                prev = ev.getHash();
            }
        });

        assertEquals(List.of(new LabTurnaround("LACEN-BA", 1, 60, 60, 1)), report("2026-12-01", "2026-12-01"));
    }

    @Test
    void politicaVigenteEhUsadaNaAuditoria() {
        laudada("T5C-PV", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T13:00:00Z");
        assertEquals(1, report("2026-12-01", "2026-12-01").size());
        data.tx.executeWithoutResult(st -> data.transitions
                .findByFromStatusAndToStatus(SampleStatus.SEQUENCIADA, SampleStatus.LAUDADA)
                .ifPresent(data.transitions::delete));
        assertEquals(List.of(), report("2026-12-01", "2026-12-01"));
    }

    @Test
    void amostraSemRecebimentoEhDesconsiderada() {
        data.guard(SampleStatus.CADASTRADA, SampleStatus.LAUDADA, "TRUE");
        Sample s = data.bare("T5C-NR", Priority.ROTINA, Protocol.LIG, "2026-01-01T00:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        data.event(s, "m", "STATUS:LAUDADA", "2026-12-01T13:00:00Z", null);
        data.setStatus(s, SampleStatus.LAUDADA);
        assertEquals(List.of(), report("2026-12-01", "2026-12-01"));
    }

    @Test
    void quantidadeDeComandosSqlNaoCresceComAmostras() {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        String[] labs = {"LACEN-BA", "FIOCRUZ-BA", "UNEB-LAB", "UK-PARTNER"};
        for (int i = 0; i < 60; i++) {
            Sample s = laudada("T5C-Q" + i, labs[i % 4], "2026-12-01T12:00:00Z", "2026-12-03T15:00:00Z");
            if (i % 5 == 0) {
                data.suspension(s, "2026-12-02T13:00:00Z", "2026-12-02T14:00:00Z");
            }
            if (i % 7 == 0) {
                data.anchor(s);
            }
        }
        stats.clear();
        long start = System.nanoTime();
        List<LabTurnaround> r = report("2026-12-01", "2026-12-31");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        long statements = stats.getPrepareStatementCount();
        assertEquals(4, r.size());
        assertEquals(60, r.stream().mapToInt(LabTurnaround::samples).sum());
        assertTrue(statements <= 15, "comandos SQL: " + statements);
        assertTrue(elapsedMs < 5_000, "relatório levou " + elapsedMs + " ms");
    }
}
