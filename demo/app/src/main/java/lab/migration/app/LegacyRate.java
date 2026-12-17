package lab.migration.app;

import lab.migration.storage.Policy;
import java.math.BigDecimal;

/** Deliberate cycle for the architecture exercise. Never registered as a bean. */
public class LegacyRate {
    public BigDecimal monthly(Policy policy) {
        return policy.getInstallment().multiply(BigDecimal.valueOf(12));
    }
    public boolean flag(Policy policy) { return new LegacyReview().manual(policy); }
}
