package com.labtrack.web;

import com.labtrack.domain.*;
import com.labtrack.exception.BusinessException;
import com.labtrack.exception.NotFoundException;
import com.labtrack.repository.CustodyEventRepository;
import com.labtrack.repository.LaboratoryRepository;
import com.labtrack.repository.SampleRepository;
import com.labtrack.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/samples")
public class SampleController {
    public record CreateSampleRequest(@NotBlank String code, @NotNull Priority priority, @NotNull Protocol protocol,
                                      @NotNull Instant collectedAt, @NotBlank String labCode) { }

    public record SampleResponse(Long id, String code, String priority, String protocol, Instant collectedAt,
                                 String labCode, String status) {
        static SampleResponse of(Sample s) {
            return new SampleResponse(s.getId(), s.getCode(), s.getPriority().name(), s.getProtocol().name(),
                    s.getCollectedAt(), s.getLaboratory().getCode(), s.getStatus().name());
        }
    }

    public record AppendEventRequest(@NotBlank String eventId, @NotBlank String actor, @NotBlank String action,
                                     BigDecimal temperatureC) { }

    public record EventResponse(int seq, String eventId, int canonVersion, String actor, String action,
                                Instant occurredAt, BigDecimal temperatureC, String prevHash, String hash) {
        static EventResponse of(CustodyEvent e) {
            return new EventResponse(e.getSeq(), e.getEventId(), e.getCanonVersion(), e.getActor(), e.getAction(),
                    e.getOccurredAt(), e.getTemperatureC(), e.getPrevHash(), e.getHash());
        }
    }

    public record TransitionBody(@NotBlank String operationId, @NotNull SampleStatus target,
                                 @NotBlank String actor, boolean emergency) { }

    private final SampleRepository samples;
    private final LaboratoryRepository labs;
    private final CustodyEventRepository events;
    private final CustodyLedger ledger;
    private final ChainVerificationService chains;
    private final SampleStateMachine stateMachine;
    private final Clock clock;

    public SampleController(SampleRepository samples, LaboratoryRepository labs, CustodyEventRepository events,
                            CustodyLedger ledger, ChainVerificationService chains,
                            SampleStateMachine stateMachine, Clock clock) {
        this.samples = samples;
        this.labs = labs;
        this.events = events;
        this.ledger = ledger;
        this.chains = chains;
        this.stateMachine = stateMachine;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SampleResponse create(@Valid @RequestBody CreateSampleRequest req) {
        Laboratory lab = labs.findByCode(req.labCode()).orElseThrow(() -> new NotFoundException("Laboratório", req.labCode()));
        Sample s = samples.save(new Sample(req.code(), req.priority(), req.protocol(), req.collectedAt(), lab,
                SampleStatus.CADASTRADA));
        ledger.append(s, "SISTEMA", "CADASTRO", clock.instant(), null);
        return SampleResponse.of(s);
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public SampleResponse get(@PathVariable Long id) {
        return SampleResponse.of(samples.findById(id).orElseThrow(() -> new NotFoundException("Amostra", id)));
    }

    @GetMapping("/{id}/events")
    @Transactional(readOnly = true)
    public List<EventResponse> events(@PathVariable Long id) {
        return events.findBySampleIdOrderBySeqAsc(id).stream().map(EventResponse::of).toList();
    }

    @PostMapping("/{id}/events")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public EventResponse appendEvent(@PathVariable Long id, @Valid @RequestBody AppendEventRequest req) {
        if (req.action().startsWith("STATUS:")) {
            throw new BusinessException("RESERVED_ACTION");
        }
        Sample s = samples.findById(id).orElseThrow(() -> new NotFoundException("Amostra", id));
        return EventResponse.of(ledger.append(s, req.eventId(), req.actor(), req.action(), clock.instant(), req.temperatureC()));
    }

    @GetMapping("/{id}/chain")
    public ChainVerification verifyChain(@PathVariable Long id) {
        return chains.verify(id);
    }

    @PostMapping("/{id}/transitions")
    public TransitionResult transition(@PathVariable Long id, @Valid @RequestBody TransitionBody body) {
        return stateMachine.transition(new TransitionRequest(body.operationId(), id, body.target(), body.actor(), body.emergency()));
    }
}
