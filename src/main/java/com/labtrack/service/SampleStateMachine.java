package com.labtrack.service;

import com.labtrack.config.LabTrackProperties;
import com.labtrack.domain.OperationRecord;
import com.labtrack.domain.Sample;
import com.labtrack.domain.SampleStatus;
import com.labtrack.domain.StatusTransition;
import com.labtrack.exception.BusinessException;
import com.labtrack.exception.NotFoundException;
import com.labtrack.repository.OperationRecordRepository;
import com.labtrack.repository.SampleRepository;
import com.labtrack.repository.StatusTransitionRepository;
import com.labtrack.service.apoio.ConcurrencyRetry;
import com.labtrack.util.Fingerprints;
import com.labtrack.util.GuardTokens;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class SampleStateMachine {
    static final String KIND = "TRANSITION";

    private final SampleRepository samples;
    private final StatusTransitionRepository transitions;
    private final OperationRecordRepository operations;
    private final GuardFacts facts;
    private final StatusWriter writer;
    private final TransactionTemplate tx;
    private final LabTrackProperties props;
    private final Clock clock;

    public SampleStateMachine(SampleRepository samples, StatusTransitionRepository transitions,
                              OperationRecordRepository operations, GuardFacts facts, StatusWriter writer,
                              TransactionTemplate tx, LabTrackProperties props, Clock clock) {
        this.samples = samples;
        this.transitions = transitions;
        this.operations = operations;
        this.facts = facts;
        this.writer = writer;
        this.tx = tx;
        this.props = props;
        this.clock = clock;
    }

    public TransitionResult transition(TransitionRequest req) {
        Optional<String> violation = req.formatViolation();
        if (violation.isPresent()) {
            throw new BusinessException(violation.get());
        }
        String fingerprint = Fingerprints.transition(req);
        return ConcurrencyRetry.run(props.getTransition().getMaxAttempts(),
                () -> tx.execute(status -> attempt(req, fingerprint)));
    }

    private TransitionResult attempt(TransitionRequest req, String fingerprint) {
        if (req.sampleId() == null) {
            throw new NotFoundException("Amostra", null);
        }
        Sample sample = samples.lockById(req.sampleId())
                .orElseThrow(() -> new NotFoundException("Amostra", req.sampleId()));

        Optional<OperationRecord> previous = operations.findByOperationId(req.operationId());
        if (previous.isPresent()) {
            OperationRecord rec = previous.get();
            if (KIND.equals(rec.getKind()) && fingerprint.equals(rec.getFingerprint())) {
                return new TransitionResult(req.sampleId(), SampleStatus.valueOf(rec.getOutcome()), true);
            }
            throw new BusinessException("OPERATION_ID_CONFLICT");
        }

        SampleStatus target = req.target();
        StatusTransition rule = transitions.findByFromStatusAndToStatus(sample.getStatus(), target)
                .orElseThrow(() -> new BusinessException("TRANSITION_NOT_ALLOWED"));

        Expr guard = GuardParser.parse(rule.getGuardExpression());
        Map<String, Boolean> memo = new HashMap<>();
        if (!guard.eval(atom -> memo.computeIfAbsent(atom, a -> facts.fact(a, sample, req)))) {
            throw new BusinessException("GUARD_FAILED");
        }

        writer.apply(sample, target, req.actor());
        operations.save(new OperationRecord(req.operationId(), KIND, fingerprint, target.name(), clock.instant()));
        return new TransitionResult(req.sampleId(), target, false);
    }

    // ---------------------------------------------------------------- expressões de guarda

    @FunctionalInterface
    interface FactSource {
        boolean get(String atom);
    }

    interface Expr {
        boolean eval(FactSource f);
    }

    record Atom(String name) implements Expr {
        public boolean eval(FactSource f) { return f.get(name); }
    }

    record Not(Expr inner) implements Expr {
        public boolean eval(FactSource f) { return !inner.eval(f); }
    }

    record And(Expr left, Expr right) implements Expr {
        public boolean eval(FactSource f) { return left.eval(f) && right.eval(f); }
    }

    record Or(Expr left, Expr right) implements Expr {
        public boolean eval(FactSource f) { return left.eval(f) || right.eval(f); }
    }

    /**
     * Gramática (precedência NOT > AND > OR, binários associativos à esquerda):
     * or := and ('OR' and)* ; and := un ('AND' un)* ; un := 'NOT' un | prim ; prim := ATOM | '(' or ')'
     */
    static final class GuardParser {
        private final List<String> tokens;
        private int pos;

        private GuardParser(List<String> tokens) {
            this.tokens = tokens;
        }

        static Expr parse(String text) {
            List<String> tokens;
            try {
                tokens = GuardTokens.tokenize(text);
            } catch (IllegalArgumentException e) {
                throw invalid();
            }
            if (tokens.isEmpty()) {
                throw invalid();
            }
            GuardParser p = new GuardParser(tokens);
            Expr e = p.or();
            if (p.pos != tokens.size()) {
                throw invalid();
            }
            return e;
        }

        private Expr or() {
            Expr left = and();
            while (peekIs("OR")) {
                pos++;
                left = new Or(left, and());
            }
            return left;
        }

        private Expr and() {
            Expr left = unary();
            while (peekIs("AND")) {
                pos++;
                left = new And(left, unary());
            }
            return left;
        }

        private Expr unary() {
            if (peekIs("NOT")) {
                pos++;
                return new Not(unary());
            }
            return primary();
        }

        private Expr primary() {
            if (pos >= tokens.size()) {
                throw invalid();
            }
            String t = tokens.get(pos++);
            if (t.equals("(")) {
                Expr inner = or();
                if (!peekIs(")")) {
                    throw invalid();
                }
                pos++;
                return inner;
            }
            if (GuardFacts.ATOMS.contains(t)) {
                return new Atom(t);
            }
            throw invalid();
        }

        private boolean peekIs(String s) {
            return pos < tokens.size() && tokens.get(pos).equals(s);
        }

        private static BusinessException invalid() {
            return new BusinessException("INVALID_GUARD");
        }
    }
}
