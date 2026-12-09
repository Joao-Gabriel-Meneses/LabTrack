package com.labtrack.service;

import com.labtrack.domain.CustodyEvent;
import com.labtrack.domain.RunSlot;
import com.labtrack.domain.Sample;
import com.labtrack.repository.CustodyEventRepository;
import com.labtrack.repository.ReagentReservationRepository;
import com.labtrack.repository.RunSlotRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

@Service
public class GuardFacts {
    public static final Set<String> ATOMS = Set.of("TRUE", "CHAIN_VALID", "HAS_RUN_SLOT", "HAS_REAGENTS", "TEMP_OK", "EMERGENCY");

    private static final BigDecimal MAX_TEMP = new BigDecimal("8.0");

    private final ChainVerificationService chains;
    private final RunSlotRepository slots;
    private final ReagentReservationRepository reservations;
    private final CustodyEventRepository events;

    public GuardFacts(ChainVerificationService chains, RunSlotRepository slots,
                      ReagentReservationRepository reservations, CustodyEventRepository events) {
        this.chains = chains;
        this.slots = slots;
        this.reservations = reservations;
        this.events = events;
    }

    public boolean fact(String atom, Sample sample, TransitionRequest request) {
        return switch (atom) {
            case "TRUE" -> true;
            case "CHAIN_VALID" -> chains.verify(sample.getId()).valid();
            case "HAS_RUN_SLOT" -> slots.existsBySampleId(sample.getId());
            case "HAS_REAGENTS" -> {
                Optional<RunSlot> slot = slots.findBySampleId(sample.getId());
                yield slot.isPresent() && reservations.existsByRunCode(slot.get().getRun().getCode());
            }
            case "TEMP_OK" -> events.findTopBySampleIdAndTemperatureCIsNotNullOrderBySeqDesc(sample.getId())
                    .map(CustodyEvent::getTemperatureC)
                    .map(t -> t.compareTo(MAX_TEMP) <= 0)
                    .orElse(true);
            case "EMERGENCY" -> request.emergency();
            default -> throw new IllegalArgumentException("fato desconhecido: " + atom);
        };
    }
}
