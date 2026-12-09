package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.domain.CustodyCheckpoint;
import com.labtrack.domain.CustodyEvent;
import com.labtrack.domain.Sample;
import com.labtrack.repository.CustodyCheckpointRepository;
import com.labtrack.repository.CustodyEventRepository;
import com.labtrack.repository.SampleRepository;
import com.labtrack.util.CanonicalFormat;
import com.labtrack.util.FaultPoint;
import com.labtrack.util.Hashing;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class CustodyLedger {
    private final CustodyEventRepository events;
    private final CustodyCheckpointRepository checkpoints;
    private final SampleRepository samples;
    private final LabTrackProperties props;
    private final FaultPoint faults;
    private final Clock clock;

    public CustodyLedger(CustodyEventRepository events, CustodyCheckpointRepository checkpoints,
                         SampleRepository samples, LabTrackProperties props, FaultPoint faults, Clock clock) {
        this.events = events;
        this.checkpoints = checkpoints;
        this.samples = samples;
        this.props = props;
        this.faults = faults;
        this.clock = clock;
    }

    public String genesisHash(Sample sample) {
        return Hashing.sha256Hex("GENESIS:" + sample.getCode() + ":" + props.getCustody().getGenesisSalt());
    }

    public static String chainHash(String prevHash, CustodyEvent event) {
        return Hashing.sha256Hex(prevHash + "\n" + CanonicalFormat.of(event));
    }

    @Transactional
    public CustodyEvent append(Sample sample, String actor, String action, Instant occurredAt, BigDecimal temperatureC) {
        return append(sample, "EV-" + UUID.randomUUID(), actor, action, occurredAt, temperatureC);
    }

    @Transactional
    public CustodyEvent append(Sample sample, String eventId, String actor, String action,
                               Instant occurredAt, BigDecimal temperatureC) {
        return write(sample, eventId, CanonicalFormat.CURRENT, actor, action, occurredAt, temperatureC);
    }

    @Transactional
    public CustodyEvent importLegacy(Sample sample, String eventId, String actor, String action,
                                     Instant occurredAt, BigDecimal temperatureC) {
        return write(sample, eventId, CanonicalFormat.LEGACY, actor, action, occurredAt, temperatureC);
    }

    @Transactional
    public CustodyCheckpoint anchor(Sample sample) {
        CustodyEvent last = events.findTopBySampleIdOrderBySeqDesc(sample.getId())
                .orElseThrow(() -> new IllegalStateException("amostra sem eventos"));
        Optional<CustodyCheckpoint> existing = checkpoints.findBySampleId(sample.getId());
        if (existing.isPresent()) {
            existing.get().update(last.getSeq(), last.getHash(), clock.instant());
            return existing.get();
        }
        return checkpoints.save(new CustodyCheckpoint(sample, last.getSeq(), last.getHash(), clock.instant()));
    }

    @Transactional
    public CustodyEvent importReplica(Sample sample, String eventId, int seq, String prevHash, String actor,
                                      String action, Instant occurredAt, BigDecimal temperatureC) {
        samples.lockById(sample.getId());
        CustodyEvent e = new CustodyEvent(sample, seq, eventId, CanonicalFormat.CURRENT, actor, action, occurredAt,
                temperatureC);
        e.setPrevHash(prevHash);
        e.setHash(chainHash(prevHash, e));
        CustodyEvent saved = events.save(e);
        faults.check("LEDGER_APPEND");
        return saved;
    }

    private CustodyEvent write(Sample sample, String eventId, int canonVersion, String actor, String action,
                               Instant occurredAt, BigDecimal temperatureC) {
        samples.lockById(sample.getId());
        Optional<CustodyEvent> last = events.findTopBySampleIdOrderBySeqDesc(sample.getId());
        int seq = last.map(e -> e.getSeq() + 1).orElse(1);
        String prev = last.map(CustodyEvent::getHash).orElseGet(() -> genesisHash(sample));
        CustodyEvent e = new CustodyEvent(sample, seq, eventId, canonVersion, actor, action, occurredAt, temperatureC);
        e.setPrevHash(prev);
        e.setHash(chainHash(prev, e));
        CustodyEvent saved = events.save(e);
        faults.check("LEDGER_APPEND");
        return saved;
    }
}
