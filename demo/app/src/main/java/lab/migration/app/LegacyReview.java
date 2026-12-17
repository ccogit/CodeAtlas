package lab.migration.app;

import lab.migration.storage.Policy;
import java.math.BigDecimal;

/** Deliberately wrong for non-monthly premiums. */
public class LegacyReview {
    public boolean manual(Policy policy) {
        return new LegacyRate().monthly(policy).compareTo(new BigDecimal("2500")) > 0;
    }
}
