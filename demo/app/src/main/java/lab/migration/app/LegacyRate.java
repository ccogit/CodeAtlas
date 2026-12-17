package lab.migration.app;

import lab.migration.storage.Vertrag;
import java.math.BigDecimal;

/** Deliberate cycle for the architecture exercise. Never registered as a bean. */
public class LegacyRate {
    public BigDecimal monthly(Vertrag vertrag) {
        return vertrag.getBeitrag().getInstallment().multiply(BigDecimal.valueOf(12));
    }
    public boolean flag(Vertrag vertrag) { return new LegacyReview().manual(vertrag); }
}
