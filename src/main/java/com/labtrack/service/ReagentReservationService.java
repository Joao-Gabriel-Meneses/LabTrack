package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.domain.OperationRecord;
import com.labtrack.domain.Reagent;
import com.labtrack.domain.ReagentLot;
import com.labtrack.domain.ReagentReservation;
import com.labtrack.exception.BusinessException;
import com.labtrack.exception.InsufficientStockException;
import com.labtrack.repository.OperationRecordRepository;
import com.labtrack.repository.ReagentLotRepository;
import com.labtrack.repository.ReagentRepository;
import com.labtrack.repository.ReagentReservationRepository;
import com.labtrack.service.apoio.ConcurrencyRetry;
import com.labtrack.service.apoio.MinCostFlow;
import com.labtrack.util.Fingerprints;
import com.labtrack.util.FlowGraph;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ReagentReservationService {
    static final String KIND = "RESERVATION";
    static final ZoneId REFERENCE_ZONE = ZoneId.of("America/Bahia");
    private static final Comparator<ReservationResult.Line> LINE_ORDER = Comparator
            .comparing(ReservationResult.Line::reagentCode)
            .thenComparing(ReservationResult.Line::lotCode);

    private final ReagentRepository reagents;
    private final ReagentLotRepository lots;
    private final ReagentReservationRepository reservations;
    private final ReservationRecorder recorder;
    private final OperationRecordRepository operations;
    private final TransactionTemplate tx;
    private final LabTrackProperties props;
    private final Clock clock;

    public ReagentReservationService(ReagentRepository reagents, ReagentLotRepository lots,
                                     ReagentReservationRepository reservations, ReservationRecorder recorder,
                                     OperationRecordRepository operations, TransactionTemplate tx,
                                     LabTrackProperties props, Clock clock) {
        this.reagents = reagents;
        this.lots = lots;
        this.reservations = reservations;
        this.recorder = recorder;
        this.operations = operations;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    public ReservationResult reserve(ReservationRequest req) {
        Optional<String> violation = req.formatViolation();
        if (violation.isPresent()) {
            throw new BusinessException(violation.get());
        }
        String fingerprint = Fingerprints.reservation(req);
        return ConcurrencyRetry.run(props.getReagent().getMaxAttempts(),
                () -> tx.execute(status -> attempt(req, fingerprint)));
    }

    private ReservationResult attempt(ReservationRequest req, String fingerprint) {
        List<String> codes = req.items().stream().map(ReservationRequest.Item::reagentCode).sorted().toList();

        Map<String, Reagent> reagentByCode = new HashMap<>();
        for (Reagent r : reagents.findByCodeIn(codes)) {
            reagentByCode.put(r.getCode(), r);
        }
        for (String code : codes) {
            if (!reagentByCode.containsKey(code)) {
                throw new BusinessException("REAGENT_NOT_FOUND");
            }
        }

        // Bloqueia os lotes candidatos (ordem fixa) antes de carregá-los: estoque atual e sem deadlock.
        List<String> lotCodes = new ArrayList<>(lots.findCodesServingAny(codes));
        lotCodes.sort(Comparator.naturalOrder());
        List<ReagentLot> locked = new ArrayList<>(lotCodes.size());
        for (String lotCode : lotCodes) {
            lots.lockByCode(lotCode).ifPresent(locked::add);
        }

        Optional<OperationRecord> previous = operations.findByOperationId(req.requestId());
        if (previous.isPresent()) {
            OperationRecord rec = previous.get();
            if (KIND.equals(rec.getKind()) && fingerprint.equals(rec.getFingerprint())) {
                return replay(req);
            }
            throw new BusinessException("OPERATION_ID_CONFLICT");
        }

        if (!locked.isEmpty()) {
            lots.findWithFamiliesByIdIn(locked.stream().map(ReagentLot::getId).toList());
        }
        LocalDate today = LocalDate.ofInstant(clock.instant(), REFERENCE_ZONE);
        List<ReagentLot> usable = new ArrayList<>();
        for (ReagentLot lot : locked) {
            if (!lot.getExpiresOn().isBefore(today) && lot.getStockUnits() > 0) {
                usable.add(lot);
            }
        }

        List<ReservationRequest.Item> items = new ArrayList<>(req.items());
        items.sort(Comparator.comparing(ReservationRequest.Item::reagentCode));
        int f = items.size();
        int l = usable.size();
        int source = 0;
        int sink = f + l + 1;
        FlowGraph g = new FlowGraph(f + l + 2);
        long demand = 0;
        int[][] edgeIds = new int[f][l];
        for (int i = 0; i < f; i++) {
            ReservationRequest.Item item = items.get(i);
            demand += item.units();
            g.addEdge(source, 1 + i, item.units(), 0);
            for (int j = 0; j < l; j++) {
                ReagentLot lot = usable.get(j);
                edgeIds[i][j] = lot.serves(item.reagentCode())
                        ? g.addEdge(1 + i, 1 + f + j, item.units(), ChronoUnit.DAYS.between(today, lot.getExpiresOn()))
                        : -1;
            }
        }
        for (int j = 0; j < l; j++) {
            g.addEdge(1 + f + j, sink, usable.get(j).getStockUnits(), 0);
        }
        MinCostFlow.Result result = MinCostFlow.solve(g, source, sink, demand, false);
        if (result.flow() < demand) {
            throw new InsufficientStockException();
        }

        List<ReservationResult.Line> lines = new ArrayList<>();
        int[] used = new int[l];
        for (int i = 0; i < f; i++) {
            String family = items.get(i).reagentCode();
            for (int j = 0; j < l; j++) {
                if (edgeIds[i][j] < 0) {
                    continue;
                }
                int units = g.edge(edgeIds[i][j]).flow();
                if (units > 0) {
                    lines.add(new ReservationResult.Line(family, usable.get(j).getCode(), units));
                    used[j] += units;
                }
            }
        }
        lines.sort(LINE_ORDER);

        Map<String, ReagentLot> lotByCode = new HashMap<>();
        for (ReagentLot lot : usable) {
            lotByCode.put(lot.getCode(), lot);
        }
        for (ReservationResult.Line line : lines) {
            recorder.record(req.requestId(), reagentByCode.get(line.reagentCode()), lotByCode.get(line.lotCode()),
                    req.runCode(), line.units());
        }
        for (int j = 0; j < l; j++) {
            if (used[j] > 0) {
                ReagentLot lot = usable.get(j);
                lot.setStockUnits(lot.getStockUnits() - used[j]);
            }
        }
        operations.save(new OperationRecord(req.requestId(), KIND, fingerprint, "OK", clock.instant()));
        return new ReservationResult(req.requestId(), req.runCode(), List.copyOf(lines), false);
    }

    private ReservationResult replay(ReservationRequest req) {
        List<ReservationResult.Line> lines = new ArrayList<>();
        for (ReagentReservation r : reservations.findByRequestIdWithReagent(req.requestId())) {
            lines.add(new ReservationResult.Line(r.getReagent().getCode(), r.getLot().getCode(), r.getUnits()));
        }
        lines.sort(LINE_ORDER);
        return new ReservationResult(req.requestId(), req.runCode(), List.copyOf(lines), true);
    }
}
