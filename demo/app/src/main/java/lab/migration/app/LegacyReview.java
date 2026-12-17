package lab.migration.app;

import lab.migration.storage.Vertrag;
import java.math.BigDecimal;

/** Deliberately wrong for non-monthly premiums. */
public class LegacyReview {
    public boolean manual(Vertrag vertrag) {
        return new LegacyRate().monthly(vertrag).compareTo(new BigDecimal("2500")) > 0;
    }
}
