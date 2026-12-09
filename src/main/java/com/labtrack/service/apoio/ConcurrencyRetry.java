package com.labtrack.service.apoio;

import com.labtrack.exception.BusinessException;
import com.labtrack.exception.NotFoundException;
import com.labtrack.util.FaultPoint;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Executa uma tentativa transacional repetindo-a apenas diante de conflitos de infraestrutura
 * ligados à concorrência. Falhas simuladas e erros de negócio são propagados imediatamente.
 */
public final class ConcurrencyRetry {
    public static final String EXHAUSTED = "CONCURRENCY_EXHAUSTED";

    private ConcurrencyRetry() {
    }

    public static <T> T run(int maxAttempts, Supplier<T> attempt) {
        int limit = Math.max(1, maxAttempts);
        for (int n = 1; n <= limit; n++) {
            try {
                return attempt.get();
            } catch (RuntimeException e) {
                FaultPoint.SimulatedFailure simulated = find(e, FaultPoint.SimulatedFailure.class);
                if (simulated != null) {
                    throw simulated;
                }
                if (e instanceof BusinessException || e instanceof NotFoundException) {
                    throw e;
                }
                if (!isConcurrencyConflict(e)) {
                    throw e;
                }
                if (n < limit) {
                    backoff(n);
                }
            }
        }
        throw new BusinessException(EXHAUSTED);
    }

    public static boolean isConcurrencyConflict(Throwable t) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < 32; c = c.getCause() == c ? null : c.getCause(), depth++) {
            if (c instanceof ConcurrencyFailureException
                    || c instanceof DataIntegrityViolationException
                    || c instanceof jakarta.persistence.OptimisticLockException
                    || c instanceof jakarta.persistence.PessimisticLockException
                    || c instanceof jakarta.persistence.LockTimeoutException
                    || c instanceof org.hibernate.StaleStateException
                    || c instanceof org.hibernate.exception.LockAcquisitionException
                    || c instanceof org.hibernate.exception.ConstraintViolationException
                    || c instanceof org.hibernate.PessimisticLockException
                    || c instanceof java.sql.SQLTransactionRollbackException) {
                return true;
            }
            if (c instanceof SQLException se) {
                int code = se.getErrorCode();
                String state = se.getSQLState();
                if (code == 90131 || code == 40001 || code == 50200 || code == 23505 || code == 23001
                        || (state != null && (state.startsWith("40") || state.equals("23505")))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static <X extends Throwable> X find(Throwable t, Class<X> type) {
        int depth = 0;
        for (Throwable c = t; c != null && depth < 32; c = c.getCause() == c ? null : c.getCause(), depth++) {
            if (type.isInstance(c)) {
                return type.cast(c);
            }
        }
        return null;
    }

    private static void backoff(int attempt) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(1, 3 + Math.min(attempt, 10) * 2));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
