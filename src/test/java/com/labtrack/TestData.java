package com.labtrack;

import com.labtrack.domain.*;
import com.labtrack.repository.*;
import com.labtrack.service.CustodyLedger;
import com.labtrack.util.FaultPoint;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class TestData {
    public static final Set<Integer> BLOCKED = Set.of(5, 17, 18, 60, 90);
    public static final List<String> FAMILIES = List.of("KIT-LIG-SQK114", "FLOWCELL-R10", "PRIMER-CHIKV-V3", "BEADS-AMPURE");
    public static final Object[][] LOTS = {
            {"LIG-A", 30, 40, "KIT-LIG-SQK114"},
            {"LIG-B", 20, 200, "KIT-LIG-SQK114"},
            {"FC-1", 12, 90, "FLOWCELL-R10"},
            {"FC-OLD", 5, -1, "FLOWCELL-R10"},
            {"PR-1", 150, 365, "PRIMER-CHIKV-V3"},
            {"PR-2", 50, 20, "PRIMER-CHIKV-V3"},
            {"BD-1", 80, 120, "BEADS-AMPURE"},
            {"MIX-UNI", 10, 60, "KIT-LIG-SQK114", "BEADS-AMPURE"}};
    public static final java.time.ZoneId BAHIA = java.time.ZoneId.of("America/Bahia");
    public static final String[][] TRANSITIONS = {
            {"CADASTRADA", "RECEBIDA", "TEMP_OK OR EMERGENCY"},
            {"RECEBIDA", "ALOCADA", "HAS_RUN_SLOT"},
            {"ALOCADA", "SEQUENCIADA", "CHAIN_VALID AND HAS_RUN_SLOT AND (HAS_REAGENTS OR EMERGENCY)"},
            {"SEQUENCIADA", "LAUDADA", "CHAIN_VALID"},
            {"CADASTRADA", "DESCARTADA", "TRUE"},
            {"RECEBIDA", "DESCARTADA", "TRUE"},
            {"ALOCADA", "DESCARTADA", "EMERGENCY OR NOT CHAIN_VALID"},
            {"SEQUENCIADA", "DESCARTADA", "CHAIN_VALID"}};

    public static final Map<String, Object[]> CALENDARS = Map.of(
            "LACEN-BA", new Object[]{"America/Bahia", LocalTime.of(8, 0), LocalTime.of(18, 0), LocalTime.of(12, 0), LocalTime.of(13, 0), 1440},
            "FIOCRUZ-BA", new Object[]{"America/Bahia", LocalTime.of(7, 0), LocalTime.of(19, 0), null, null, 960},
            "UNEB-LAB", new Object[]{"America/Manaus", LocalTime.of(8, 0), LocalTime.of(17, 0), LocalTime.of(12, 0), LocalTime.of(13, 30), 600},
            "UK-PARTNER", new Object[]{"Europe/London", LocalTime.of(9, 0), LocalTime.of(17, 0), null, null, 480});

    public static final String[][] HOLIDAYS = {
            {"2026-11-02", null, "Finados"}, {"2026-11-20", null, "Consciência Negra"}, {"2026-12-25", null, "Natal"},
            {"2026-12-08", "LACEN-BA", "Feriado municipal de Salvador"}, {"2026-12-08", "FIOCRUZ-BA", "Feriado municipal de Salvador"},
            {"2026-12-28", "UK-PARTNER", "Bank holiday"}};
    private static final Map<SampleStatus, List<SampleStatus>> PATH = Map.of(
            SampleStatus.CADASTRADA, List.of(),
            SampleStatus.RECEBIDA, List.of(SampleStatus.RECEBIDA),
            SampleStatus.ALOCADA, List.of(SampleStatus.RECEBIDA, SampleStatus.ALOCADA),
            SampleStatus.SEQUENCIADA, List.of(SampleStatus.RECEBIDA, SampleStatus.ALOCADA, SampleStatus.SEQUENCIADA),
            SampleStatus.LAUDADA, List.of(SampleStatus.RECEBIDA, SampleStatus.ALOCADA, SampleStatus.SEQUENCIADA, SampleStatus.LAUDADA),
            SampleStatus.DESCARTADA, List.of(SampleStatus.DESCARTADA));

    public final SampleRepository samples;
    public final LaboratoryRepository labs;
    public final CustodyEventRepository events;
    public final CustodyCheckpointRepository checkpoints;
    public final SequencingRunRepository runs;
    public final RunSlotRepository slots;
    public final BarcodeRepository barcodes;
    public final BarcodeRestrictionRepository restrictions;
    public final ReagentRepository reagents;
    public final ReagentLotRepository lots;
    public final ReagentReservationRepository reservations;
    public final OperationRecordRepository operations;
    public final StatusTransitionRepository transitions;
    public final SuspensionRepository suspensions;
    public final HolidayRepository holidays;
    public final LabCalendarRepository calendars;
    public final CustodyLedger ledger;
    public final FaultPoint faults;
    public final TransactionTemplate tx;

    public TestData(SampleRepository samples, LaboratoryRepository labs, CustodyEventRepository events,
                    CustodyCheckpointRepository checkpoints, SequencingRunRepository runs, RunSlotRepository slots,
                    BarcodeRepository barcodes, BarcodeRestrictionRepository restrictions, ReagentRepository reagents,
                    ReagentLotRepository lots,
                    ReagentReservationRepository reservations, OperationRecordRepository operations,
                    StatusTransitionRepository transitions, SuspensionRepository suspensions,
                    HolidayRepository holidays, LabCalendarRepository calendars, CustodyLedger ledger,
                    FaultPoint faults, TransactionTemplate tx) {
        this.samples = samples;
        this.labs = labs;
        this.events = events;
        this.checkpoints = checkpoints;
        this.runs = runs;
        this.slots = slots;
        this.barcodes = barcodes;
        this.restrictions = restrictions;
        this.reagents = reagents;
        this.lots = lots;
        this.reservations = reservations;
        this.operations = operations;
        this.transitions = transitions;
        this.suspensions = suspensions;
        this.holidays = holidays;
        this.calendars = calendars;
        this.ledger = ledger;
        this.faults = faults;
        this.tx = tx;
    }

    public void reset() {
        faults.reset();
        tx.executeWithoutResult(s -> {
            slots.deleteAllInBatch();
            reservations.deleteAllInBatch();
            operations.deleteAllInBatch();
            suspensions.deleteAllInBatch();
            checkpoints.deleteAllInBatch();
            restrictions.deleteAllInBatch();
            events.deleteAllInBatch();
            samples.deleteAllInBatch();
            runs.deleteAllInBatch();
            transitions.deleteAllInBatch();
            for (String[] t : TRANSITIONS) {
                transitions.save(new StatusTransition(SampleStatus.valueOf(t[0]), SampleStatus.valueOf(t[1]), t[2]));
            }
            for (Barcode b : barcodes.findAll()) {
                int p = b.getPosition();
                b.setBlocked(BLOCKED.contains(p));
                b.setChemistry(p <= 32 ? BarcodeChemistry.LIG : p <= 64 ? BarcodeChemistry.RAP : BarcodeChemistry.UNI);
            }
            replaceLots(LOTS);
            for (LabCalendar c : calendars.findAllWithLab()) {
                Object[] d = CALENDARS.get(c.getLaboratory().getCode());
                c.reconfigure((String) d[0], (LocalTime) d[1], (LocalTime) d[2], (LocalTime) d[3], (LocalTime) d[4], (Integer) d[5]);
            }
            holidays.deleteAllInBatch();
            for (String[] h : HOLIDAYS) {
                holidays.save(new Holiday(java.time.LocalDate.parse(h[0]),
                        h[1] == null ? null : labs.findByCode(h[1]).orElseThrow(), h[2]));
            }
        });
    }

    public Sample sample(String code, Priority priority, Protocol protocol, String collectedAt, String labCode,
                         SampleStatus status) {
        return tx.execute(s -> {
            Laboratory lab = labs.findByCode(labCode).orElseThrow();
            Instant t = Instant.parse(collectedAt);
            Sample sample = samples.save(new Sample(code, priority, protocol, t, lab, SampleStatus.CADASTRADA));
            ledger.append(sample, "sistema", "CADASTRO", t.plusSeconds(60), null);
            int k = 2;
            for (SampleStatus st : PATH.get(status)) {
                ledger.append(sample, "sistema", "STATUS:" + st.name(), t.plusSeconds(60L * k++), null);
            }
            sample.setStatus(status);
            return sample;
        });
    }

    public Sample bare(String code, Priority priority, Protocol protocol, String collectedAt, String labCode,
                       SampleStatus status) {
        return tx.execute(s -> samples.save(new Sample(code, priority, protocol, Instant.parse(collectedAt),
                labs.findByCode(labCode).orElseThrow(), status)));
    }

    public CustodyEvent event(Sample sample, String actor, String action, String at, String temperature) {
        return tx.execute(s -> ledger.append(samples.findById(sample.getId()).orElseThrow(), actor, action,
                Instant.parse(at), temperature == null ? null : new BigDecimal(temperature)));
    }

    public CustodyEvent event(Sample sample, String eventId, String actor, String action, String at, String temperature) {
        return tx.execute(s -> ledger.append(samples.findById(sample.getId()).orElseThrow(), eventId, actor, action,
                Instant.parse(at), temperature == null ? null : new BigDecimal(temperature)));
    }

    public CustodyEvent legacy(Sample sample, String eventId, String actor, String action, String at, String temperature) {
        return tx.execute(s -> ledger.importLegacy(samples.findById(sample.getId()).orElseThrow(), eventId, actor,
                action, Instant.parse(at), temperature == null ? null : new BigDecimal(temperature)));
    }

    public CustodyEvent replica(Sample sample, String eventId, int seq, String prevHash, String actor, String action,
                                String at, String temperature) {
        return ledger.importReplica(sample, eventId, seq, prevHash, actor, action, Instant.parse(at),
                temperature == null ? null : new BigDecimal(temperature));
    }

    public CustodyCheckpoint anchor(Sample sample) {
        return tx.execute(s -> ledger.anchor(samples.findById(sample.getId()).orElseThrow()));
    }

    public void setStatus(Sample sample, SampleStatus status) {
        tx.executeWithoutResult(s -> samples.findById(sample.getId()).orElseThrow().setStatus(status));
    }

    public SequencingRun run(String code) {
        return runs.save(new SequencingRun(code, Instant.parse("2026-12-01T12:00:00Z")));
    }

    public void restrict(Sample sample, String barcodeCode) {
        tx.executeWithoutResult(s -> restrictions.save(
                new BarcodeRestriction(samples.findById(sample.getId()).orElseThrow(), barcodeCode)));
    }

    public void restrictAll(Sample sample, java.util.Collection<String> barcodeCodes) {
        tx.executeWithoutResult(s -> {
            Sample fresh = samples.findById(sample.getId()).orElseThrow();
            for (String code : barcodeCodes) {
                restrictions.save(new BarcodeRestriction(fresh, code));
            }
        });
    }

    public void suspension(Sample sample, String from, String to) {
        tx.executeWithoutResult(s -> suspensions.save(new Suspension(samples.findById(sample.getId()).orElseThrow(),
                Instant.parse(from), Instant.parse(to), "teste")));
    }

    public void barcode(int position, BarcodeChemistry chemistry, boolean blocked) {
        tx.executeWithoutResult(s -> barcodes.findAll().stream().filter(b -> b.getPosition() == position)
                .forEach(b -> { b.setChemistry(chemistry); b.setBlocked(blocked); }));
    }

    public void blockAllBarcodes() {
        tx.executeWithoutResult(s -> barcodes.findAll().forEach(b -> b.setBlocked(true)));
    }

    public void guard(SampleStatus from, SampleStatus to, String expression) {
        tx.executeWithoutResult(s -> {
            var row = transitions.findByFromStatusAndToStatus(from, to);
            if (row.isPresent()) {
                row.get().setGuardExpression(expression);
            } else {
                transitions.save(new StatusTransition(from, to, expression));
            }
        });
    }

    public SampleStatus statusOf(Sample s) {
        return samples.findById(s.getId()).orElseThrow().getStatus();
    }

    public List<CustodyEvent> chain(Sample s) {
        return events.findBySampleIdOrderBySeqAsc(s.getId());
    }

    public java.time.LocalDate today() {
        return java.time.LocalDate.now(BAHIA);
    }

    public void lots(Object[]... specs) {
        tx.executeWithoutResult(s -> {
            reservations.deleteAllInBatch();
            replaceLots(specs);
        });
    }

    private void replaceLots(Object[][] specs) {
        lots.deleteAll();
        lots.flush();
        for (Reagent r : reagents.findAll()) {
            if (!FAMILIES.contains(r.getCode())) {
                reagents.delete(r);
            }
        }
        reagents.flush();
        java.time.LocalDate today = today();
        for (Object[] spec : specs) {
            Set<Reagent> fams = new java.util.HashSet<>();
            for (int i = 3; i < spec.length; i++) {
                String code = (String) spec[i];
                fams.add(reagents.findByCode(code).orElseGet(() -> reagents.saveAndFlush(new Reagent(code))));
            }
            lots.save(new ReagentLot((String) spec[0], (Integer) spec[1], today.plusDays((Integer) spec[2]), fams));
        }
        lots.flush();
    }

    public int lotStock(String lotCode) {
        return lots.findByCode(lotCode).orElseThrow().getStockUnits();
    }

    public java.util.Map<String, Integer> lotStocks() {
        java.util.Map<String, Integer> m = new java.util.TreeMap<>();
        for (ReagentLot l : lots.findAll()) {
            m.put(l.getCode(), l.getStockUnits());
        }
        return m;
    }
}
