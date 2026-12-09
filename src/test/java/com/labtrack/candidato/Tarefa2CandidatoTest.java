package com.labtrack.candidato;

import com.labtrack.TestData;
import com.labtrack.domain.*;
import com.labtrack.exception.BusinessException;
import com.labtrack.exception.NotFoundException;
import com.labtrack.service.AllocationResult;
import com.labtrack.service.RunPlateAllocator;
import com.labtrack.service.SlotView;
import com.labtrack.util.FaultPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa2CandidatoTest {
    @Autowired TestData data;
    @Autowired RunPlateAllocator allocator;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private Sample recebida(String code, Priority p, Protocol protocol, String collectedAt, String lab) {
        return data.sample(code, p, protocol, collectedAt, lab, SampleStatus.RECEBIDA);
    }

    private String code(BusinessException e) {
        return e.getCode();
    }

    private Map<String, Barcode> barcodesByCode() {
        return data.barcodes.findAll().stream().collect(Collectors.toMap(Barcode::getCode, b -> b));
    }

    @Test
    void precedenciaDasValidacoes() {
        Sample naoRecebida = data.sample("P2-NR", Priority.URGENTE, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        Sample ok = recebida("P2-OK", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA");

        assertThrows(NotFoundException.class, () -> allocator.allocate("NAO-EXISTE", List.of()));

        data.run("RUN-P2");
        assertEquals("EMPTY_ALLOCATION", code(assertThrows(BusinessException.class, () -> allocator.allocate("RUN-P2", List.of()))));
        assertEquals("DUPLICATE_SAMPLE", code(assertThrows(BusinessException.class,
                () -> allocator.allocate("RUN-P2", List.of(ok.getId(), ok.getId())))));
        assertThrows(NotFoundException.class, () -> allocator.allocate("RUN-P2", List.of(987654L, naoRecebida.getId())));
        assertEquals("SAMPLE_NOT_RECEIVED", code(assertThrows(BusinessException.class,
                () -> allocator.allocate("RUN-P2", List.of(ok.getId(), naoRecebida.getId())))));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(ok));
        assertEquals(0, data.slots.countByRunId(data.runs.findByCode("RUN-P2").orElseThrow().getId()));

        allocator.allocate("RUN-P2", List.of(ok.getId()));
        assertEquals("RUN_ALREADY_ALLOCATED", code(assertThrows(BusinessException.class, () -> allocator.allocate("RUN-P2", List.of()))));
        Sample outra = recebida("P2-OUTRA", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA");
        assertEquals("RUN_ALREADY_ALLOCATED", code(assertThrows(BusinessException.class,
                () -> allocator.allocate("RUN-P2", List.of(outra.getId(), outra.getId())))));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(outra));
    }

    @Test
    void semBarcodesParaControles() {
        data.blockAllBarcodes();
        data.barcode(70, BarcodeChemistry.UNI, false);
        data.run("RUN-BX");
        Sample a = recebida("BX-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA");
        assertEquals("BARCODES_EXHAUSTED", code(assertThrows(BusinessException.class,
                () -> allocator.allocate("RUN-BX", List.of(a.getId())))));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(a));
        assertEquals(0, data.slots.countByRunId(data.runs.findByCode("RUN-BX").orElseThrow().getId()));
    }

    @Test
    void ordemDePrioridadeControlesERegistros() {
        data.run("RUN-O");
        Sample pesquisa = recebida("O-P", Priority.PESQUISA, Protocol.RAP, "2026-01-10T01:00:00Z", "UNEB-LAB");
        Sample rotinaB = recebida("O-RB", Priority.ROTINA, Protocol.LIG, "2026-01-10T05:00:00Z", "LACEN-BA");
        Sample rotinaA = recebida("O-RA", Priority.ROTINA, Protocol.LIG, "2026-01-10T05:00:00Z", "FIOCRUZ-BA");
        Sample rotinaCedo = recebida("O-RZ", Priority.ROTINA, Protocol.RAP, "2026-01-10T04:00:00Z", "LACEN-BA");
        Sample urgente = recebida("O-U", Priority.URGENTE, Protocol.LIG, "2026-01-10T09:00:00Z", "UK-PARTNER");
        List<Sample> all = List.of(pesquisa, rotinaB, rotinaA, rotinaCedo, urgente);
        Map<Long, Integer> eventsBefore = new HashMap<>();
        for (Sample s : all) {
            eventsBefore.put(s.getId(), data.chain(s).size());
        }

        AllocationResult r = allocator.allocate("RUN-O", all.stream().map(Sample::getId).toList());

        assertEquals("RUN-O", r.runCode());
        assertEquals(List.of(), r.overflowSampleCodes());
        assertEquals(List.of("A1", "B1", "C1", "D1", "E1", "G12", "H12"), r.slots().stream().map(SlotView::well).toList());
        assertEquals(List.of(0, 1, 2, 3, 4, 94, 95), r.slots().stream().map(SlotView::wellIndex).toList());
        assertEquals(Arrays.asList("O-U", "O-RZ", "O-RA", "O-RB", "O-P", null, null),
                r.slots().stream().map(SlotView::sampleCode).toList());
        assertEquals(Arrays.asList(null, null, null, null, null, "NEGATIVO", "POSITIVO"),
                r.slots().stream().map(SlotView::controlType).toList());

        Map<String, Barcode> bcs = barcodesByCode();
        Map<String, Protocol> protocolByCode = all.stream().collect(Collectors.toMap(Sample::getCode, Sample::getProtocol));
        assertEquals(7, r.slots().stream().map(SlotView::barcode).distinct().count());
        for (SlotView v : r.slots()) {
            Barcode b = bcs.get(v.barcode());
            assertNotNull(b);
            assertFalse(b.isBlocked());
            if (v.sampleCode() != null) {
                assertTrue(b.getChemistry().accepts(protocolByCode.get(v.sampleCode())), v.toString());
            }
        }

        Long runId = data.runs.findByCode("RUN-O").orElseThrow().getId();
        List<RunSlot> persisted = data.slots.findByRunIdOrderByWellIndexAsc(runId);
        assertEquals(7, persisted.size());
        assertEquals(r.slots().stream().map(SlotView::barcode).toList(), persisted.stream().map(RunSlot::getBarcode).toList());

        for (Sample s : all) {
            assertEquals(SampleStatus.ALOCADA, data.statusOf(s));
            List<CustodyEvent> chain = data.chain(s);
            assertEquals(eventsBefore.get(s.getId()) + 1, chain.size());
            CustodyEvent last = chain.get(chain.size() - 1);
            assertEquals("STATUS:ALOCADA", last.getAction());
            assertEquals("ALLOCATOR", last.getActor());
        }
    }

    @Test
    void restricoesEBloqueiosSaoRespeitados() {
        data.run("RUN-R");
        Sample s = recebida("R-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA");
        Map<String, Barcode> bcs = barcodesByCode();
        List<String> proibidos = new ArrayList<>();
        for (Barcode b : bcs.values()) {
            if (b.getChemistry().accepts(Protocol.LIG) && !b.getCode().equals("BC07")) {
                proibidos.add(b.getCode());
            }
        }
        data.restrictAll(s, proibidos);
        AllocationResult r = allocator.allocate("RUN-R", List.of(s.getId()));
        assertEquals("BC07", r.slots().get(0).barcode());
        assertEquals("R-A", r.slots().get(0).sampleCode());
    }

    @Test
    void amostraSemBarcodeCompativelFicaDeFora() {
        data.run("RUN-S");
        data.barcode(7, BarcodeChemistry.LIG, true);
        Sample a = recebida("S-A", Priority.URGENTE, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA");
        Sample b = recebida("S-B", Priority.ROTINA, Protocol.RAP, "2026-01-10T09:00:00Z", "LACEN-BA");
        Sample c = recebida("S-C", Priority.PESQUISA, Protocol.LIG, "2026-01-10T08:00:00Z", "LACEN-BA");
        List<String> proibidos = new ArrayList<>();
        for (Barcode bc : data.barcodes.findAll()) {
            if (bc.getChemistry().accepts(Protocol.LIG)) {
                proibidos.add(bc.getCode());
            }
        }
        data.restrictAll(a, proibidos);
        data.restrictAll(c, proibidos);

        AllocationResult r = allocator.allocate("RUN-S", List.of(c.getId(), b.getId(), a.getId()));

        assertEquals(List.of("S-A", "S-C"), r.overflowSampleCodes());
        assertEquals(List.of("A1", "G12", "H12"), r.slots().stream().map(SlotView::well).toList());
        assertEquals("S-B", r.slots().get(0).sampleCode());
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(a));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(c));
        assertEquals(SampleStatus.ALOCADA, data.statusOf(b));
    }

    @Test
    void urgentesTemPrioridadeSobreQuantidade() {
        data.run("RUN-U");
        Sample r1 = recebida("U-R1", Priority.ROTINA, Protocol.LIG, "2026-01-10T01:00:00Z", "LACEN-BA");
        Sample r2 = recebida("U-R2", Priority.PESQUISA, Protocol.LIG, "2026-01-10T00:00:00Z", "LACEN-BA");
        Sample u = recebida("U-U", Priority.URGENTE, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA");
        List<String> outros = data.barcodes.findAll().stream().map(Barcode::getCode).filter(c -> !c.equals("BC01")).toList();
        for (Sample s : List.of(r1, r2, u)) {
            data.restrictAll(s, outros);
        }

        AllocationResult r = allocator.allocate("RUN-U", List.of(r1.getId(), r2.getId(), u.getId()));

        assertEquals(List.of("U-R1", "U-R2"), r.overflowSampleCodes());
        assertEquals(List.of("A1", "G12", "H12"), r.slots().stream().map(SlotView::well).toList());
        assertEquals("U-U", r.slots().get(0).sampleCode());
        assertEquals("BC01", r.slots().get(0).barcode());
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(r1));
    }

    @Test
    void emparelhamentoMaximizaTotalEntreAsOpcoesComUrgentes() {
        data.run("RUN-M");
        Sample u = recebida("M-U", Priority.URGENTE, Protocol.LIG, "2026-01-10T09:00:00Z", "LACEN-BA");
        Sample r1 = recebida("M-R1", Priority.ROTINA, Protocol.LIG, "2026-01-10T01:00:00Z", "LACEN-BA");
        Sample r2 = recebida("M-R2", Priority.ROTINA, Protocol.LIG, "2026-01-10T02:00:00Z", "LACEN-BA");
        List<String> todos = data.barcodes.findAll().stream().map(Barcode::getCode).toList();
        data.restrictAll(u, todos.stream().filter(c -> !c.equals("BC01") && !c.equals("BC02")).toList());
        data.restrictAll(r1, todos.stream().filter(c -> !c.equals("BC01")).toList());
        data.restrictAll(r2, todos.stream().filter(c -> !c.equals("BC01")).toList());

        AllocationResult r = allocator.allocate("RUN-M", List.of(r1.getId(), r2.getId(), u.getId()));

        assertEquals(1, r.overflowSampleCodes().size());
        assertTrue(Set.of("M-R1", "M-R2").contains(r.overflowSampleCodes().get(0)));
        assertEquals("M-U", r.slots().get(0).sampleCode());
        assertEquals("BC02", r.slots().get(0).barcode());
        assertEquals("BC01", r.slots().get(1).barcode());
    }

    @Test
    void falhaDuranteAlocacaoNaoDeixaEfeitos() {
        data.run("RUN-F");
        Sample a = recebida("F-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA");
        Sample b = recebida("F-B", Priority.ROTINA, Protocol.LIG, "2026-01-10T11:00:00Z", "LACEN-BA");
        int eventsA = data.chain(a).size();
        int eventsB = data.chain(b).size();
        data.faults.failOnCall("LEDGER_APPEND", 2);

        assertThrows(FaultPoint.SimulatedFailure.class, () -> allocator.allocate("RUN-F", List.of(a.getId(), b.getId())));

        Long runId = data.runs.findByCode("RUN-F").orElseThrow().getId();
        assertEquals(0, data.slots.countByRunId(runId));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(a));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(b));
        assertEquals(eventsA, data.chain(a).size());
        assertEquals(eventsB, data.chain(b).size());

        data.faults.reset();
        AllocationResult r = allocator.allocate("RUN-F", List.of(a.getId(), b.getId()));
        assertEquals(4, r.slots().size());
        assertEquals(4, data.slots.countByRunId(runId));
    }

    @Test
    void muitasAmostrasRespeitamLimitesEmTempoHabil() {
        data.run("RUN-G");
        String[] labs = {"LACEN-BA", "FIOCRUZ-BA", "UNEB-LAB", "UK-PARTNER"};
        Priority[] prios = {Priority.ROTINA, Priority.URGENTE, Priority.PESQUISA};
        List<Long> ids = new ArrayList<>();
        Map<String, Sample> byCode = new HashMap<>();
        for (int i = 0; i < 150; i++) {
            Sample s = data.bare(String.format("G-%03d", i), prios[i % 3], i % 2 == 0 ? Protocol.LIG : Protocol.RAP,
                    "2026-01-10T00:00:00Z", labs[i % 4], SampleStatus.RECEBIDA);
            ids.add(s.getId());
            byCode.put(s.getCode(), s);
        }
        long start = System.nanoTime();
        AllocationResult r = allocator.allocate("RUN-G", ids);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue(elapsedMs < 10_000, "alocação levou " + elapsedMs + " ms");

        List<SlotView> samples = r.slots().stream().filter(v -> v.sampleCode() != null).toList();
        assertEquals(89, samples.size());
        assertEquals(61, r.overflowSampleCodes().size());
        assertEquals(r.slots().size(), r.slots().stream().map(SlotView::barcode).distinct().count());
        for (int i = 0; i < samples.size(); i++) {
            assertEquals(i, samples.get(i).wellIndex());
        }
        for (int i = 1; i < r.slots().size(); i++) {
            assertTrue(r.slots().get(i - 1).wellIndex() < r.slots().get(i).wellIndex());
        }
        Map<String, Long> perLab = samples.stream()
                .collect(Collectors.groupingBy(v -> byCode.get(v.sampleCode()).getLaboratory().getId().toString(), Collectors.counting()));
        perLab.values().forEach(n -> assertTrue(n <= 40));
        long urgentes = samples.stream().filter(v -> byCode.get(v.sampleCode()).getPriority() == Priority.URGENTE).count();
        assertEquals(50, urgentes);
        List<String> overflow = r.overflowSampleCodes();
        List<String> ordenado = overflow.stream().map(byCode::get).sorted(Sample.PRIORITY_ORDER).map(Sample::getCode).toList();
        assertEquals(ordenado, overflow);
        for (int i = 1; i < samples.size(); i++) {
            assertTrue(Sample.PRIORITY_ORDER.compare(byCode.get(samples.get(i - 1).sampleCode()),
                    byCode.get(samples.get(i).sampleCode())) < 0);
        }
    }
}
