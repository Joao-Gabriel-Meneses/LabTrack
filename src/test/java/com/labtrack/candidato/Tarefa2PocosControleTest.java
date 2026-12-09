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

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"labtrack.run.positive-control-well=A1", "labtrack.run.negative-control-well=C1"})
@ActiveProfiles("test")
class Tarefa2PocosControleTest {
    @Autowired TestData data;
    @Autowired RunPlateAllocator allocator;

    @BeforeEach
    void setUp() {
        data.reset();
    }

    @Test
    void controlesNasPosicoesConfiguradas() {
        data.run("RUN-C");
        Sample a = data.sample("C-A", Priority.ROTINA, Protocol.LIG, "2026-01-10T01:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);
        Sample b = data.sample("C-B", Priority.ROTINA, Protocol.RAP, "2026-01-10T02:00:00Z", "LACEN-BA", SampleStatus.RECEBIDA);

        AllocationResult r = allocator.allocate("RUN-C", List.of(b.getId(), a.getId()));

        assertEquals(List.of("A1", "B1", "C1", "D1"), r.slots().stream().map(SlotView::well).toList());
        assertEquals(Arrays.asList("POSITIVO", null, "NEGATIVO", null), r.slots().stream().map(SlotView::controlType).toList());
        assertEquals(Arrays.asList(null, "C-A", null, "C-B"), r.slots().stream().map(SlotView::sampleCode).toList());
        assertEquals(4, r.slots().stream().map(SlotView::barcode).distinct().count());
    }
}
