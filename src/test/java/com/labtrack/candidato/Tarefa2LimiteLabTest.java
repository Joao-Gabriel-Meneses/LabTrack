package com.labtrack.candidato;

import com.labtrack.TestData;
import com.labtrack.domain.*;
import com.labtrack.service.AllocationResult;
import com.labtrack.service.RunPlateAllocator;
import com.labtrack.service.SlotView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "labtrack.run.max-per-lab=1")
@ActiveProfiles("test")
class Tarefa2LimiteLabTest {
    @Autowired TestData data;
    @Autowired RunPlateAllocator allocator;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    private Sample recebida(String code, Priority p, String collectedAt, String lab) {
        return data.sample(code, p, Protocol.LIG, collectedAt, lab, SampleStatus.RECEBIDA);
    }

    private void permitirApenas(Sample s, String barcode) {
        data.restrictAll(s, data.barcodes.findAll().stream().map(Barcode::getCode).filter(c -> !c.equals(barcode)).toList());
    }

    @Test
    void limitePorLaboratorio() {
        data.run("RUN-L1");
        Sample a = recebida("L-A", Priority.ROTINA, "2026-01-10T01:00:00Z", "LACEN-BA");
        Sample b = recebida("L-B", Priority.ROTINA, "2026-01-10T02:00:00Z", "LACEN-BA");
        Sample c = recebida("L-C", Priority.ROTINA, "2026-01-10T03:00:00Z", "FIOCRUZ-BA");

        AllocationResult r = allocator.allocate("RUN-L1", List.of(a.getId(), b.getId(), c.getId()));

        assertEquals(1, r.overflowSampleCodes().size());
        assertTrue(Set.of("L-A", "L-B").contains(r.overflowSampleCodes().get(0)));
        assertEquals(List.of("A1", "B1", "G12", "H12"), r.slots().stream().map(SlotView::well).toList());
        assertEquals("L-C", r.slots().get(1).sampleCode());
    }

    @Test
    void urgenteVenceMesmoReduzindoTotal() {
        data.run("RUN-L2");
        Sample u = recebida("L2-U", Priority.URGENTE, "2026-01-10T09:00:00Z", "LACEN-BA");
        Sample r1 = recebida("L2-R1", Priority.ROTINA, "2026-01-10T01:00:00Z", "LACEN-BA");
        Sample r2 = recebida("L2-R2", Priority.ROTINA, "2026-01-10T02:00:00Z", "FIOCRUZ-BA");
        permitirApenas(u, "BC01");
        permitirApenas(r1, "BC02");
        permitirApenas(r2, "BC01");

        AllocationResult r = allocator.allocate("RUN-L2", List.of(r1.getId(), r2.getId(), u.getId()));

        assertEquals(List.of("L2-R1", "L2-R2"), r.overflowSampleCodes());
        assertEquals("L2-U", r.slots().get(0).sampleCode());
        assertEquals(List.of("A1", "G12", "H12"), r.slots().stream().map(SlotView::well).toList());
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(r1));
        assertEquals(SampleStatus.RECEBIDA, data.statusOf(r2));
    }

    @Test
    void escolhaGulosaNaoEhOtima() {
        data.run("RUN-L3");
        Sample u1 = recebida("L3-U1", Priority.URGENTE, "2026-01-10T01:00:00Z", "LACEN-BA");
        Sample u2 = recebida("L3-U2", Priority.URGENTE, "2026-01-10T02:00:00Z", "FIOCRUZ-BA");
        Sample r = recebida("L3-R", Priority.ROTINA, "2026-01-10T00:00:00Z", "LACEN-BA");
        permitirApenas(u1, "BC01");
        permitirApenas(u2, "BC01");
        permitirApenas(r, "BC02");

        AllocationResult res = allocator.allocate("RUN-L3", List.of(u1.getId(), u2.getId(), r.getId()));

        assertEquals(List.of("L3-U1"), res.overflowSampleCodes());
        assertEquals(List.of("L3-U2", "L3-R"), res.slots().stream().map(SlotView::sampleCode).limit(2).toList());
        assertEquals("BC01", res.slots().get(0).barcode());
        assertEquals("BC02", res.slots().get(1).barcode());
    }
}
