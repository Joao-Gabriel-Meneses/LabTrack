package com.labtrack.web;

import com.labtrack.domain.SequencingRun;
import com.labtrack.exception.NotFoundException;
import com.labtrack.repository.RunSlotRepository;
import com.labtrack.repository.SequencingRunRepository;
import com.labtrack.service.AllocationResult;
import com.labtrack.service.RunPlateAllocator;
import com.labtrack.service.SlotView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.util.List;

@RestController
@RequestMapping("/api/runs")
public class RunController {
    public record CreateRunRequest(@NotBlank String code) { }

    public record AllocationRequest(@NotEmpty List<Long> sampleIds) { }

    private final SequencingRunRepository runs;
    private final RunSlotRepository slots;
    private final RunPlateAllocator allocator;
    private final Clock clock;

    public RunController(SequencingRunRepository runs, RunSlotRepository slots, RunPlateAllocator allocator, Clock clock) {
        this.runs = runs;
        this.slots = slots;
        this.allocator = allocator;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public String create(@Valid @RequestBody CreateRunRequest req) {
        return runs.save(new SequencingRun(req.code(), clock.instant())).getCode();
    }

    @PostMapping("/{code}/allocation")
    public AllocationResult allocate(@PathVariable String code, @Valid @RequestBody AllocationRequest req) {
        return allocator.allocate(code, req.sampleIds());
    }

    @GetMapping("/{code}/slots")
    @Transactional(readOnly = true)
    public List<SlotView> slots(@PathVariable String code) {
        SequencingRun run = runs.findByCode(code).orElseThrow(() -> new NotFoundException("Corrida", code));
        return slots.findByRunIdOrderByWellIndexAsc(run.getId()).stream()
                .map(s -> new SlotView(s.getWell(), s.getWellIndex(),
                        s.getSample() == null ? null : s.getSample().getCode(),
                        s.getControlType() == null ? null : s.getControlType().name(),
                        s.getBarcode()))
                .toList();
    }
}
