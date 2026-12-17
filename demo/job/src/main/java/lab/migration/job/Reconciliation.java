package lab.migration.job;

import lab.migration.domain.RunSummary;

/** Applies to an initially empty target and one row per contract. */
public class Reconciliation {
    public void verify(RunSummary result) {
        long written = result.counts().written();
        if (written != result.policies() || written != result.published()
                || result.rejects() != result.counts().skipped()) {
            throw new IllegalStateException("Mismatch: check duplicate policy numbers and outbox: " + result);
        }
    }
}
