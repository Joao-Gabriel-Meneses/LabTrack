package com.labtrack.web;

import com.labtrack.domain.*;
import com.labtrack.repository.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {
    public record LabView(String code, String name) { }

    public record LotView(String code, int stockUnits, LocalDate expiresOn, List<String> families) { }

    public record RunView(String code, Instant createdAt, long slots) { }

    public record RuleView(String from, String to, String guard) { }

    public record ReservationLineView(String requestId, String runCode, String reagentCode, String lotCode, int units,
                                      Instant createdAt) { }

    private final SampleRepository samples;
    private final LaboratoryRepository labs;
    private final ReagentRepository reagents;
    private final ReagentLotRepository lots;
    private final ReagentReservationRepository reservations;
    private final SequencingRunRepository runs;
    private final RunSlotRepository slots;
    private final StatusTransitionRepository transitions;

    public CatalogController(SampleRepository samples, LaboratoryRepository labs, ReagentRepository reagents,
                             ReagentLotRepository lots, ReagentReservationRepository reservations,
                             SequencingRunRepository runs, RunSlotRepository slots,
                             StatusTransitionRepository transitions) {
        this.samples = samples;
        this.labs = labs;
        this.reagents = reagents;
        this.lots = lots;
        this.reservations = reservations;
        this.runs = runs;
        this.slots = slots;
        this.transitions = transitions;
    }

    @GetMapping("/samples")
    @Transactional(readOnly = true)
    public List<SampleController.SampleResponse> samples() {
        return samples.findAll().stream()
                .sorted(Comparator.comparing(Sample::getCode))
                .map(SampleController.SampleResponse::of)
                .toList();
    }

    @GetMapping("/labs")
    @Transactional(readOnly = true)
    public List<LabView> labs() {
        return labs.findAll().stream()
                .sorted(Comparator.comparing(Laboratory::getCode))
                .map(l -> new LabView(l.getCode(), l.getName()))
                .toList();
    }

    @GetMapping("/reagents")
    @Transactional(readOnly = true)
    public List<String> reagents() {
        return reagents.findAll().stream().map(Reagent::getCode).sorted().toList();
    }

    @GetMapping("/lots")
    @Transactional(readOnly = true)
    public List<LotView> lots() {
        return lots.findAll().stream()
                .sorted(Comparator.comparing(ReagentLot::getCode))
                .map(l -> new LotView(l.getCode(), l.getStockUnits(), l.getExpiresOn(),
                        l.getFamilies().stream().map(Reagent::getCode).sorted().toList()))
                .toList();
    }

    @GetMapping("/reservations")
    @Transactional(readOnly = true)
    public List<ReservationLineView> reservations() {
        return reservations.findAll().stream()
                .map(r -> new ReservationLineView(r.getRequestId(), r.getRunCode(), r.getReagent().getCode(),
                        r.getLot().getCode(), r.getUnits(), r.getCreatedAt()))
                .sorted(Comparator.comparing(ReservationLineView::createdAt).reversed()
                        .thenComparing(ReservationLineView::requestId)
                        .thenComparing(ReservationLineView::reagentCode)
                        .thenComparing(ReservationLineView::lotCode))
                .toList();
    }

    @GetMapping("/runs")
    @Transactional(readOnly = true)
    public List<RunView> runs() {
        return runs.findAll().stream()
                .sorted(Comparator.comparing(SequencingRun::getCode))
                .map(r -> new RunView(r.getCode(), r.getCreatedAt(), slots.countByRunId(r.getId())))
                .toList();
    }

    @GetMapping("/transitions")
    @Transactional(readOnly = true)
    public List<RuleView> transitions() {
        return transitions.findAll().stream()
                .map(t -> new RuleView(t.getFromStatus().name(), t.getToStatus().name(), t.getGuardExpression()))
                .sorted(Comparator.comparing(RuleView::from).thenComparing(RuleView::to))
                .toList();
    }
}
