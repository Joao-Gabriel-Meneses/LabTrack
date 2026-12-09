package com.labtrack;

import com.labtrack.domain.*;
import com.labtrack.service.LabTurnaround;
import com.labtrack.service.TurnaroundReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class Tarefa5RelatorioTurnaroundTest {
    @Autowired TestData data;
    @Autowired TurnaroundReportService service;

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

    @Test
    void descontaPausaDeAlmoco() {
        laudada("T5-A", "LACEN-BA", "2026-12-01T12:00:00Z", "2026-12-01T18:00:00Z");
        assertEquals(List.of(new LabTurnaround("LACEN-BA", 1, 300, 300, 1)),
                service.report(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));
    }

    @Test
    void suspensoesSobrepostasContamUmaVez() {
        Sample s = laudada("T5-B", "FIOCRUZ-BA", "2026-12-01T11:00:00Z", "2026-12-01T21:00:00Z");
        data.suspension(s, "2026-12-01T13:00:00Z", "2026-12-01T16:00:00Z");
        data.suspension(s, "2026-12-01T15:00:00Z", "2026-12-01T17:00:00Z");
        assertEquals(List.of(new LabTurnaround("FIOCRUZ-BA", 1, 360, 360, 1)),
                service.report(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1)));
    }
}
