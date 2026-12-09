package com.labtrack.config;

import com.labtrack.domain.*;
import com.labtrack.repository.*;
import com.labtrack.service.CustodyLedger;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class DataSeeder implements CommandLineRunner {
    private final LabTrackProperties props;
    private final LaboratoryRepository labs;
    private final SampleRepository samples;
    private final CustodyEventRepository events;
    private final SequencingRunRepository runs;
    private final CustodyLedger ledger;
    private final TransactionTemplate tx;

    public DataSeeder(LabTrackProperties props, LaboratoryRepository labs, SampleRepository samples,
                      CustodyEventRepository events, SequencingRunRepository runs,
                      CustodyLedger ledger, TransactionTemplate tx) {
        this.props = props;
        this.labs = labs;
        this.samples = samples;
        this.events = events;
        this.runs = runs;
        this.ledger = ledger;
        this.tx = tx;
    }

    @Override
    public void run(String... args) {
        if (!props.isSeedEnabled()) {
            return;
        }
        tx.executeWithoutResult(status -> seed());
    }

    private void seed() {
        String[] labCodes = {"LACEN-BA", "FIOCRUZ-BA", "UNEB-LAB", "UK-PARTNER"};
        Priority[] prios = {Priority.ROTINA, Priority.URGENTE, Priority.PESQUISA};
        Instant base = Instant.parse("2026-11-02T11:00:00Z");
        for (int i = 1; i <= 12; i++) {
            Laboratory lab = labs.findByCode(labCodes[i % 4]).orElseThrow();
            Sample s = samples.save(new Sample(String.format("AM-%04d", i), prios[i % 3],
                    i % 2 == 0 ? Protocol.LIG : Protocol.RAP, base.plus(i * 3L, ChronoUnit.HOURS), lab, SampleStatus.RECEBIDA));
            Instant t = base.plus(i * 3L + 1, ChronoUnit.HOURS);
            ledger.importLegacy(s, "LEG-" + i + "-1", "sistema", "CADASTRO", t, null);
            ledger.importLegacy(s, "LEG-" + i + "-2", " recepcao ", "TRANSPORTE", t.plus(20, ChronoUnit.MINUTES), new BigDecimal("4.25"));
            ledger.append(s, "recepcao", "STATUS:RECEBIDA", t.plus(50, ChronoUnit.MINUTES), new BigDecimal("4.10"));
            ledger.anchor(s);
        }
        CustodyEvent tampered = events.findBySampleIdOrderBySeqAsc(samples.findByCode("AM-0007").orElseThrow().getId()).get(2);
        tampered.setTemperatureC(new BigDecimal("9.80"));

        Sample rewritten = samples.findByCode("AM-0011").orElseThrow();
        String prev = ledger.genesisHash(rewritten);
        for (CustodyEvent e : events.findBySampleIdOrderBySeqAsc(rewritten.getId())) {
            if (e.getSeq() == 2) {
                e.setTemperatureC(new BigDecimal("4.30"));
            }
            e.setPrevHash(prev);
            e.setHash(CustodyLedger.chainHash(prev, e));
            prev = e.getHash();
        }

        Sample forked = samples.save(new Sample("AM-0013", Priority.URGENTE, Protocol.LIG,
                Instant.parse("2026-11-03T09:00:00Z"), labs.findByCode("LACEN-BA").orElseThrow(), SampleStatus.RECEBIDA));
        Instant f0 = Instant.parse("2026-11-03T10:00:00Z");
        ledger.append(forked, "sistema", "CADASTRO", f0, null);
        CustodyEvent received = ledger.append(forked, "recepcao", "STATUS:RECEBIDA", f0.plus(30, ChronoUnit.MINUTES), new BigDecimal("4.00"));
        ledger.append(forked, "sensor-a", "LEITURA", f0.plus(60, ChronoUnit.MINUTES), new BigDecimal("4.20"));
        CustodyEvent r3 = ledger.importReplica(forked, "REPL-3", 3, received.getHash(), "sensor-b", "LEITURA",
                f0.plus(55, ChronoUnit.MINUTES), new BigDecimal("4.30"));
        ledger.importReplica(forked, "REPL-4", 4, r3.getHash(), "sensor-b", "LEITURA",
                f0.plus(90, ChronoUnit.MINUTES), new BigDecimal("4.40"));

        runs.save(new SequencingRun("RUN-2026-001", Instant.parse("2026-11-20T12:00:00Z")));
        runs.save(new SequencingRun("RUN-2026-002", Instant.parse("2026-11-21T12:00:00Z")));
    }
}
