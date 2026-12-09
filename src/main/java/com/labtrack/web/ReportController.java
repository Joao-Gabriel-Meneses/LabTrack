package com.labtrack.web;

import com.labtrack.service.LabTurnaround;
import com.labtrack.service.TurnaroundReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final TurnaroundReportService service;

    public ReportController(TurnaroundReportService service) {
        this.service = service;
    }

    @GetMapping("/turnaround")
    public List<LabTurnaround> turnaround(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.report(from, to);
    }
}
