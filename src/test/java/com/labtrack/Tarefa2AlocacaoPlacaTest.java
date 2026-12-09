package com.labtrack;

import com.labtrack.domain.*;
import com.labtrack.exception.BusinessException;
import com.labtrack.service.AllocationResult;
import com.labtrack.service.RunPlateAllocator;
import com.labtrack.service.SlotView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa2AlocacaoPlacaTest {
    @Autowired TestData data;
    @Autowired RunPlateAllocator allocator;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    @Test
    void alocaEmOrdemDePrioridadeComControles() {
        data.run("RUN-V1");
        Sample a = data.sample("V-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        Sample b = data.sample("V-B", Priority.ROTINA, Protocol.RAP, "2026-01-10T09:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);

        AllocationResult r = allocator.allocate("RUN-V1", List.of(a.getId(), b.getId()));

        assertEquals(List.of("A1", "B1", "G12", "H12"), r.slots().stream().map(SlotView::well).toList());
        assertEquals("V-B", r.slots().get(0).sampleCode());
        assertEquals("NEGATIVO", r.slots().get(2).controlType());
        assertEquals(4L, r.slots().stream().map(SlotView::barcode).distinct().count());
        assertEquals(SampleStatus.ALOCADA, data.statusOf(a));
    }

    @Test
    void emparelhamentoNaoGuloso() {
        data.blockAllBarcodes();
        for (int p = 1; p <= 6; p++) {
            data.barcode(p, BarcodeChemistry.UNI, false);
        }
        data.run("RUN-V2");
        Sample s1 = data.sample("AM-001", Priority.ROTINA, Protocol.LIG, "2026-01-10T01:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        Sample s2 = data.sample("AM-002", Priority.ROTINA, Protocol.LIG, "2026-01-10T02:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);

        for (String bc : List.of("BC03", "BC04", "BC05", "BC06")) {
            data.restrict(s1, bc);
        }
        for (String bc : List.of("BC02", "BC03", "BC04", "BC05", "BC06")) {
            data.restrict(s2, bc);
        }

        AllocationResult r = allocator.allocate("RUN-V2", List.of(s1.getId(), s2.getId()));

        assertTrue(r.overflowSampleCodes().isEmpty());
        assertEquals("BC02", r.slots().get(0).barcode());
        assertEquals("BC01", r.slots().get(1).barcode());
    }

    @Test
    void recusaAmostraNaoRecebida() {
        data.run("RUN-V3");
        Sample a = data.sample("V-C", Priority.ROTINA, Protocol.LIG, "2026-01-10T10:00:00Z", "LACEN-BA", SampleStatus.CADASTRADA);
        BusinessException ex = assertThrows(BusinessException.class, () -> allocator.allocate("RUN-V3", List.of(a.getId())));
        assertEquals("SAMPLE_NOT_RECEIVED", ex.getCode());
    }
}
